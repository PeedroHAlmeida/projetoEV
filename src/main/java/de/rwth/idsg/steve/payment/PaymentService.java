/*
 * SteVe - SteckdosenVerwaltung - https://github.com/steve-community/steve
 * Copyright (C) 2013-2026 SteVe Community Team
 * All Rights Reserved.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package de.rwth.idsg.steve.payment;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.customer.WalletService;
import de.rwth.idsg.steve.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Payment top-up orchestration, idempotent HMAC-verified webhook processing, and daily reconciliation (C-07).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final DSLContext dsl;
    private final PaymentGateway paymentGateway;
    private final WalletService walletService;

    public record TopUpIntent(
        String paymentId,
        String gateway,
        String method,
        BigDecimal amount,
        String currency,
        String status,
        String pixQrCode
    ) {
    }

    public record PaymentStatus(
        String paymentId,
        long customerId,
        String method,
        BigDecimal amount,
        String currency,
        String status,
        Instant createdAt,
        Instant confirmedAt
    ) {
    }

    public record ReconciliationSummary(
        LocalDate date,
        int totalConfirmed,
        BigDecimal confirmedAmountBrl,
        int totalPending,
        int totalFailed
    ) {
    }

    @Transactional
    public TopUpIntent createTopUp(long customerId, BigDecimal amount, String method, String cardToken) {
        if (amount == null || amount.compareTo(new BigDecimal("1.00")) < 0) {
            throw new SteveException.BadRequest("O valor mínimo para recarga da carteira é R$ 1,00.");
        }
        BigDecimal normalized = amount.setScale(2, RoundingMode.HALF_UP);
        String normalizedMethod = method == null ? "" : method.trim().toUpperCase(Locale.ROOT);
        String paymentId = "pay_" + UUID.randomUUID().toString().replace("-", "");

        var gatewayResult = paymentGateway.createCharge(
            paymentId,
            normalized,
            WalletService.DEFAULT_CURRENCY,
            normalizedMethod,
            cardToken
        );

        dsl.execute(
            "INSERT INTO payment_transaction (payment_id, customer_id, gateway, method, amount, currency, "
                + "status, external_id, pix_qr_code) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            paymentId,
            customerId,
            paymentGateway.gatewayName(),
            normalizedMethod,
            normalized,
            WalletService.DEFAULT_CURRENCY,
            gatewayResult.status(),
            gatewayResult.externalId(),
            gatewayResult.pixQrCode()
        );

        log.info("Created top-up paymentId={} customerId={} method={} amount={} BRL",
            paymentId, customerId, normalizedMethod, normalized);
        return new TopUpIntent(
            paymentId,
            paymentGateway.gatewayName(),
            normalizedMethod,
            normalized,
            WalletService.DEFAULT_CURRENCY,
            gatewayResult.status(),
            gatewayResult.pixQrCode()
        );
    }

    public PaymentStatus getStatus(String paymentId) {
        Record rec = dsl.fetchOne(
            "SELECT payment_id, customer_id, method, amount, currency, status, created_at, confirmed_at "
                + "FROM payment_transaction WHERE payment_id = ?",
            paymentId
        );
        if (rec == null) {
            throw new SteveException.NotFound("Pagamento não encontrado.");
        }
        Timestamp createdTs = rec.get("created_at", Timestamp.class);
        Timestamp confirmedTs = rec.get("confirmed_at", Timestamp.class);
        return new PaymentStatus(
            rec.get("payment_id", String.class),
            rec.get("customer_id", Long.class),
            rec.get("method", String.class),
            rec.get("amount", BigDecimal.class).setScale(2, RoundingMode.HALF_UP),
            rec.get("currency", String.class),
            rec.get("status", String.class),
            createdTs == null ? Instant.EPOCH : createdTs.toInstant(),
            confirmedTs == null ? null : confirmedTs.toInstant()
        );
    }

    /**
     * Validates gateway identity and HMAC-SHA256 signature on the raw webhook body BEFORE JSON parsing (AF-005).
     */
    public String verifyGatewayAndSignature(String gateway, String rawPayload, String signatureHeader) {
        String expectedGateway = paymentGateway.gatewayName();
        if (gateway == null || !expectedGateway.equalsIgnoreCase(gateway.trim())) {
            throw new SteveException.BadRequest("Gateway de pagamento não suportado.");
        }
        if (signatureHeader == null || signatureHeader.isBlank()
                || !paymentGateway.verifyWebhookSignature(rawPayload, signatureHeader)) {
            log.warn("Rejected payment webhook with missing/invalid signature: gateway={}", expectedGateway);
            throw new SteveException.Unauthorized("Assinatura do webhook ausente ou inválida.");
        }
        return expectedGateway;
    }

    /**
     * Processes a gateway webhook event with HMAC verification and strict idempotency.
     *
     * @return {@code true} if newly processed, {@code false} if duplicate event was ignored
     */
    @Transactional
    public boolean processWebhook(
            String gateway,
            String providerEventId,
            String paymentId,
            String eventType,
            String rawPayload,
            String signatureHeader) {

        String normalizedGateway = verifyGatewayAndSignature(gateway, rawPayload, signatureHeader);
        if (providerEventId == null || providerEventId.isBlank()
                || paymentId == null || paymentId.isBlank()
                || eventType == null || eventType.isBlank()) {
            throw new SteveException.BadRequest("Campos obrigatórios do webhook ausentes (eventId, paymentId, eventType).");
        }

        Record existing = dsl.fetchOne(
            "SELECT event_id FROM payment_webhook_event WHERE gateway = ? AND provider_event_id = ?",
            normalizedGateway,
            providerEventId.trim()
        );
        if (existing != null) {
            log.info("Duplicate payment webhook ignored: gateway={} providerEventId={}", normalizedGateway, providerEventId);
            return false;
        }

        try {
            dsl.execute(
                "INSERT INTO payment_webhook_event (gateway, provider_event_id, payment_id, event_type, signature_valid) "
                    + "VALUES (?, ?, ?, ?, TRUE)",
                normalizedGateway,
                providerEventId.trim(),
                paymentId.trim(),
                eventType.trim()
            );
        } catch (DataIntegrityViolationException ex) {
            // Concurrent duplicate delivery hit uk_webhook_provider_event -> treat idempotently.
            log.info("Concurrent duplicate payment webhook ignored: gateway={} providerEventId={}",
                normalizedGateway, providerEventId);
            return false;
        }

        PaymentStatus payment = getStatus(paymentId.trim());
        if ("PAYMENT_CONFIRMED".equalsIgnoreCase(eventType.trim())) {
            if (!"CONFIRMED".equalsIgnoreCase(payment.status())) {
                dsl.execute(
                    "UPDATE payment_transaction SET status = 'CONFIRMED', confirmed_at = CURRENT_TIMESTAMP(6) "
                        + "WHERE payment_id = ?",
                    payment.paymentId()
                );
                walletService.credit(
                    payment.customerId(),
                    payment.amount(),
                    "payment:" + payment.paymentId(),
                    "Recarga de carteira via " + payment.method()
                );
            }
        } else if ("PAYMENT_FAILED".equalsIgnoreCase(eventType.trim())) {
            dsl.execute(
                "UPDATE payment_transaction SET status = 'FAILED' WHERE payment_id = ? AND status = 'PENDING'",
                payment.paymentId()
            );
        }

        log.info("Processed payment webhook gateway={} eventId={} paymentId={} type={}",
            normalizedGateway, providerEventId, paymentId, eventType);
        return true;
    }

    public ReconciliationSummary reconcileDaily(LocalDate date) {
        return reconcileDaily(date, TenantContext.getTenantId());
    }

    public ReconciliationSummary reconcileDaily(LocalDate date, long tenantId) {
        Instant start = date.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<Record> rows = dsl.fetch(
            "SELECT pt.status, COUNT(*) AS cnt, COALESCE(SUM(pt.amount), 0.00) AS total_amount "
                + "FROM payment_transaction pt "
                + "INNER JOIN customer_account ca ON ca.customer_id = pt.customer_id "
                + "WHERE ca.tenant_id = ? AND pt.created_at >= ? AND pt.created_at < ? "
                + "GROUP BY pt.status",
            tenantId,
            Timestamp.from(start),
            Timestamp.from(end)
        );

        int confirmed = 0;
        int pending = 0;
        int failed = 0;
        BigDecimal confirmedAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (Record r : rows) {
            String st = r.get("status", String.class);
            int cnt = r.get("cnt", Integer.class);
            if ("CONFIRMED".equalsIgnoreCase(st)) {
                confirmed = cnt;
                confirmedAmount = r.get("total_amount", BigDecimal.class).setScale(2, RoundingMode.HALF_UP);
            } else if ("PENDING".equalsIgnoreCase(st)) {
                pending = cnt;
            } else if ("FAILED".equalsIgnoreCase(st)) {
                failed = cnt;
            }
        }
        return new ReconciliationSummary(date, confirmed, confirmedAmount, pending, failed);
    }
}

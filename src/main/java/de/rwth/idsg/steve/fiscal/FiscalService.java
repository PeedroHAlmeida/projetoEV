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
package de.rwth.idsg.steve.fiscal;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * Automatic Brazilian fiscal document issuance (NFS-e / NF-e) and cancellation (C-12).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FiscalService {

    public static final int LEGAL_RETENTION_YEARS = 5;

    private final DSLContext dsl;

    public record FiscalDocument(
        String invoiceId,
        String paymentId,
        String invoiceType,
        String municipalityCode,
        String invoiceNumber,
        String status,
        BigDecimal amountBrl
    ) {
    }

    @Transactional
    public FiscalDocument issueInvoice(
            String paymentId,
            long customerId,
            BigDecimal amountBrl,
            String municipalityCode,
            String invoiceType) {
        if (paymentId == null || paymentId.isBlank()) {
            throw new SteveException.BadRequest("paymentId é obrigatório para emissão fiscal.");
        }
        if (amountBrl == null || amountBrl.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SteveException.BadRequest("Valor fiscal deve ser maior que zero.");
        }
        Record existing = dsl.fetchOne(
            "SELECT invoice_id, payment_id, invoice_type, municipality_code, invoice_number, status, amount "
                + "FROM fiscal_invoice WHERE payment_id = ?",
            paymentId
        );
        if (existing != null) {
            return map(existing);
        }

        String invoiceId = "inv_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String type = (invoiceType == null || invoiceType.isBlank()) ? "NFSE" : invoiceType.toUpperCase();
        String muni = (municipalityCode == null || municipalityCode.isBlank()) ? "3550308" : municipalityCode.trim();
        String number = type + "-" + System.currentTimeMillis();
        BigDecimal normalized = amountBrl.setScale(2, RoundingMode.HALF_UP);

        dsl.execute(
            "INSERT INTO fiscal_invoice (invoice_id, tenant_id, payment_id, customer_id, invoice_type, "
                + "municipality_code, invoice_number, status, amount, currency) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, 'ISSUED', ?, 'BRL')",
            invoiceId,
            TenantContext.getTenantId(),
            paymentId,
            customerId,
            type,
            muni,
            number,
            normalized
        );
        log.info("Issued fiscal document invoiceId={} type={} paymentId={} amount={} BRL",
            invoiceId, type, paymentId, normalized);
        return new FiscalDocument(invoiceId, paymentId, type, muni, number, "ISSUED", normalized);
    }

    @Transactional
    public void cancelInvoiceByPayment(String paymentId) {
        dsl.execute(
            "UPDATE fiscal_invoice SET status = 'CANCELLED', cancelled_at = CURRENT_TIMESTAMP(6) "
                + "WHERE payment_id = ? AND status = 'ISSUED'",
            paymentId
        );
        log.info("Cancelled fiscal document for paymentId={}", paymentId);
    }

    private static FiscalDocument map(Record r) {
        return new FiscalDocument(
            r.get("invoice_id", String.class),
            r.get("payment_id", String.class),
            r.get("invoice_type", String.class),
            r.get("municipality_code", String.class),
            r.get("invoice_number", String.class),
            r.get("status", String.class),
            r.get("amount", BigDecimal.class).setScale(2, RoundingMode.HALF_UP)
        );
    }
}

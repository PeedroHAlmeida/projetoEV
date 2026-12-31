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
package de.rwth.idsg.steve.web.api;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.customer.CustomerChargingService;
import de.rwth.idsg.steve.customer.PrivacyService;
import de.rwth.idsg.steve.customer.WalletService;
import de.rwth.idsg.steve.identity.DriverJwtService;
import de.rwth.idsg.steve.payment.PaymentService;
import de.rwth.idsg.steve.report.ReceiptService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Map;

/**
 * Driver self-service API (/api/v1/me/**) protected exclusively by MOTORISTA Bearer JWT (C-06, C-07, C-08, D-10).
 */
@RestController
@RequestMapping(value = "/api/v1/me", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class DriverMeRestController {

    private final WalletService walletService;
    private final CustomerChargingService chargingService;
    private final PaymentService paymentService;
    private final PrivacyService privacyService;
    private final ReceiptService receiptService;

    public record StartSessionRequest(
        @NotBlank(message = "Informe o identificador da estação de recarga.")
        @Size(max = 255)
        String chargeBoxId,
        @NotNull(message = "Informe o número do conector.")
        @Min(value = 1, message = "O conector deve ser maior ou igual a 1.")
        @Max(value = 99, message = "O conector informado excede o limite permitido.")
        Integer connectorId
    ) {
    }

    public record TopUpRequest(
        @NotNull(message = "Informe o valor da recarga.")
        @DecimalMin(value = "1.00", message = "O valor mínimo para recarga é R$ 1,00.")
        @DecimalMax(value = "10000.00", message = "O valor máximo por recarga é R$ 10.000,00.")
        @Digits(integer = 5, fraction = 2, message = "Informe um valor monetário com até duas casas decimais.")
        BigDecimal amount,
        @NotBlank(message = "Informe o método de pagamento (PIX ou CARD).")
        String method,
        @Size(max = 255)
        String cardToken
    ) {
    }

    public record ConsentRequest(
        @NotBlank(message = "Informe a versão dos termos.")
        @Size(max = 64)
        String termsVersion,
        @Size(max = 64)
        String legalBasis
    ) {
    }

    @GetMapping("/wallet")
    public ResponseEntity<Map<String, Object>> wallet(Authentication auth) {
        long customerId = extractCustomerId(auth);
        var summary = walletService.getOrCreateWallet(customerId);
        var entries = walletService.listEntries(customerId, 50);
        return ResponseEntity.ok(Map.of(
            "walletId", summary.walletId(),
            "balance", Map.of("amount", summary.balance().toPlainString(), "currency", summary.currency()),
            "entries", entries
        ));
    }

    @PostMapping("/wallet/topups")
    public ResponseEntity<PaymentService.TopUpIntent> createTopUp(
            Authentication auth,
            @Valid @RequestBody TopUpRequest req) {
        long customerId = extractCustomerId(auth);
        return ResponseEntity.ok(paymentService.createTopUp(customerId, req.amount(), req.method(), req.cardToken()));
    }

    @GetMapping("/sessions/current")
    public ResponseEntity<Map<String, Object>> currentSession(Authentication auth) {
        long customerId = extractCustomerId(auth);
        return chargingService.current(customerId)
            .map(s -> ResponseEntity.ok(Map.<String, Object>of("active", true, "session", s)))
            .orElseGet(() -> ResponseEntity.ok(Map.of("active", false)));
    }

    @PostMapping("/sessions/start")
    public ResponseEntity<CustomerChargingService.SessionHandle> startSession(
            Authentication auth,
            @Valid @RequestBody StartSessionRequest req) {
        long customerId = extractCustomerId(auth);
        return ResponseEntity.ok(chargingService.requestStart(customerId, req.chargeBoxId(), req.connectorId()));
    }

    @PostMapping("/sessions/{transactionId}/stop")
    public ResponseEntity<Map<String, Object>> stopSession(
            Authentication auth,
            @PathVariable int transactionId) {
        if (transactionId < 1) {
            throw new SteveException.BadRequest("Identificador da transação inválido.");
        }
        long customerId = extractCustomerId(auth);
        var taskUuid = chargingService.requestStop(customerId, transactionId);
        return ResponseEntity.ok(Map.of("taskUuid", taskUuid.toString(), "status", "PENDING"));
    }

    @GetMapping("/receipts/{transactionPk}")
    public ResponseEntity<ReceiptService.SessionReceipt> getReceipt(
            Authentication auth,
            @PathVariable int transactionPk) {
        if (transactionPk < 1) {
            throw new SteveException.BadRequest("Identificador do recibo inválido.");
        }
        long customerId = extractCustomerId(auth);
        return ResponseEntity.ok(receiptService.getReceiptForCustomer(customerId, transactionPk));
    }

    @GetMapping(value = "/receipts/{transactionPk}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> getReceiptPdf(
            Authentication auth,
            @PathVariable int transactionPk) {
        if (transactionPk < 1) {
            throw new SteveException.BadRequest("Identificador do recibo inválido.");
        }
        long customerId = extractCustomerId(auth);
        var receipt = receiptService.getReceiptForCustomer(customerId, transactionPk);
        byte[] pdf = receiptService.generateReceiptPdf(receipt);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=recibo-" + transactionPk + ".pdf")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdf);
    }

    @GetMapping("/statement")
    public ResponseEntity<ReceiptService.MonthlyStatement> getMonthlyStatement(
            Authentication auth,
            @RequestParam(required = false) String month) {
        long customerId = extractCustomerId(auth);
        YearMonth ym;
        try {
            ym = (month == null || month.isBlank()) ? YearMonth.now() : YearMonth.parse(month.trim());
        } catch (DateTimeParseException ex) {
            throw new SteveException.BadRequest("Formato de mês inválido. Utilize o padrão AAAA-MM (ex.: 2026-12).");
        }
        return ResponseEntity.ok(receiptService.buildMonthlyStatement(customerId, ym));
    }

    @PostMapping("/privacy/consent")
    public ResponseEntity<Map<String, String>> recordConsent(
            Authentication auth,
            @Valid @RequestBody ConsentRequest req) {
        long customerId = extractCustomerId(auth);
        privacyService.recordConsent(customerId, req.termsVersion(), req.legalBasis());
        return ResponseEntity.ok(Map.of("message", "Consentimento registrado com sucesso."));
    }

    @GetMapping("/privacy/export")
    public ResponseEntity<Map<String, Object>> exportData(Authentication auth) {
        long customerId = extractCustomerId(auth);
        return ResponseEntity.ok(privacyService.exportCustomerData(customerId));
    }

    @DeleteMapping("/privacy/account")
    public ResponseEntity<Map<String, String>> anonymizeAccount(Authentication auth) {
        long customerId = extractCustomerId(auth);
        privacyService.anonymizeCustomer(customerId);
        return ResponseEntity.ok(Map.of(
            "message", "Solicitação LGPD concluída: dados pessoais anonimizados e sessões encerradas."
        ));
    }

    private static long extractCustomerId(Authentication auth) {
        if (auth != null && auth.getPrincipal() instanceof DriverJwtService.DriverClaims claims) {
            return claims.accountId();
        }
        throw new IllegalStateException("Contexto de autenticação de motorista inválido.");
    }
}

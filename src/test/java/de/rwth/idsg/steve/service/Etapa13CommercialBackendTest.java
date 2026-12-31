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
package de.rwth.idsg.steve.service;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.customer.CreditAwareAuthTagService;
import de.rwth.idsg.steve.customer.CustomerChargingService;
import de.rwth.idsg.steve.customer.PrivacyService;
import de.rwth.idsg.steve.customer.WalletService;
import de.rwth.idsg.steve.payment.PaymentService;
import de.rwth.idsg.steve.payment.SandboxPaymentGateway;
import de.rwth.idsg.steve.report.ReceiptService;
import de.rwth.idsg.steve.service.dto.AuthTagContext;
import ocpp.cs._2015._10.AuthorizationStatus;
import ocpp.cs._2015._10.IdTagInfo;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for Etapa 1.3 commercial backend: C-06 (Wallet & Credit Auth),
 * C-07 (Payment Gateway & Webhooks), C-08 (LGPD Privacy), and D-10 (Receipts PDF & Email).
 */
class Etapa13CommercialBackendTest {

    @Test
    void creditAwareAuthTagServiceBlocksCustomerWithoutSufficientBalance() {
        var delegate = mock(AuthTagServiceLocal.class);
        var wallet = mock(WalletService.class);
        var dsl = mock(DSLContext.class);

        when(delegate.decideStatus("TAG-001", AuthTagContext.StationStartTx, "CP-1", 1))
            .thenReturn(new IdTagInfo().withStatus(AuthorizationStatus.ACCEPTED));

        Record customerRec = mock(Record.class);
        when(customerRec.get("customer_id", Long.class)).thenReturn(77L);
        when(dsl.fetchOne(anyString(), eq("TAG-001"))).thenReturn(customerRec);
        when(wallet.hasSufficientBalance(77L, new BigDecimal("5.00"))).thenReturn(false);

        var auth = new CreditAwareAuthTagService(delegate, wallet, dsl);
        IdTagInfo decision = auth.decideStatus("TAG-001", AuthTagContext.StationStartTx, "CP-1", 1);

        assertThat(decision.getStatus()).isEqualTo(AuthorizationStatus.BLOCKED);
    }

    @Test
    void customerChargingServiceRejectsStartWhenBalanceIsInsufficient() {
        var wallet = mock(WalletService.class);
        var remote = mock(RemoteChargingCommands.class);
        var dsl = mock(DSLContext.class);
        when(wallet.hasSufficientBalance(10L, CustomerChargingService.DEFAULT_MIN_START_BALANCE)).thenReturn(false);

        var svc = new CustomerChargingService(wallet, remote, dsl);
        assertThatThrownBy(() -> svc.requestStart(10L, "CP-1", 1))
            .isInstanceOf(SteveException.BadRequest.class);
        verify(remote, never()).startRemote(anyString(), eq(1), anyString());
    }

    @Test
    void customerChargingServiceStartsRemoteChargeWhenFunded() {
        var wallet = mock(WalletService.class);
        var remote = mock(RemoteChargingCommands.class);
        var dsl = mock(DSLContext.class);

        when(wallet.hasSufficientBalance(10L, CustomerChargingService.DEFAULT_MIN_START_BALANCE)).thenReturn(true);
        Record tagRec = mock(Record.class);
        when(tagRec.get("id_tag", String.class)).thenReturn("TAG-FUNDED");
        when(dsl.fetchOne(anyString(), eq(10L))).thenReturn(tagRec);

        UUID expectedTask = UUID.randomUUID();
        when(remote.startRemote("CP-1", 1, "TAG-FUNDED")).thenReturn(expectedTask);

        var svc = new CustomerChargingService(wallet, remote, dsl);
        var handle = svc.requestStart(10L, "CP-1", 1);

        assertThat(handle.commandTaskUuid()).isEqualTo(expectedTask);
        assertThat(handle.status()).isEqualTo("PENDING");
    }

    @Test
    void sandboxPaymentGatewayCreatesPixRejectsRawCardAndVerifiesHmac() {
        var gw = new SandboxPaymentGateway();
        gw.setWebhookSecret("test-webhook-secret-32-bytes-minimum!!");

        var pix = gw.createCharge("pay_1", new BigDecimal("50.00"), "BRL", "PIX", null);
        assertThat(pix.status()).isEqualTo("PENDING");
        assertThat(pix.pixQrCode()).startsWith("000201").contains("50.00");

        // Reject raw card number (must be tokenized tok_...)
        assertThatThrownBy(() -> gw.createCharge("pay_2", new BigDecimal("50.00"), "BRL", "CARD", "4111111111111111"))
            .isInstanceOf(SteveException.BadRequest.class);

        var card = gw.createCharge("pay_3", new BigDecimal("50.00"), "BRL", "CARD", "tok_visa_4242");
        assertThat(card.status()).isEqualTo("PENDING");

        String payload = "{\"eventId\":\"evt_1\",\"paymentId\":\"pay_1\",\"eventType\":\"PAYMENT_CONFIRMED\"}";
        String validSig = gw.computeSignature(payload);
        assertThat(gw.verifyWebhookSignature(payload, validSig)).isTrue();
        assertThat(gw.verifyWebhookSignature(payload, "deadbeef")).isFalse();
    }

    @Test
    void paymentServiceRejectsInvalidWebhookSignatureAndDeduplicatesEvents() {
        var dsl = mock(DSLContext.class);
        var gw = new SandboxPaymentGateway();
        var wallet = mock(WalletService.class);
        var paymentService = new PaymentService(dsl, gw, wallet);

        String payload = "{\"eventId\":\"evt_dup\",\"paymentId\":\"pay_1\",\"eventType\":\"PAYMENT_CONFIRMED\"}";
        assertThatThrownBy(() -> paymentService.processWebhook("sandbox", "evt_dup", "pay_1", "PAYMENT_CONFIRMED", payload, "bad-sig"))
            .isInstanceOf(SteveException.Unauthorized.class);

        // Duplicate webhook returns false and never credits wallet twice
        Record existingEvent = mock(Record.class);
        when(dsl.fetchOne(anyString(), eq("sandbox"), eq("evt_dup"))).thenReturn(existingEvent);
        String validSig = gw.computeSignature(payload);

        boolean processed = paymentService.processWebhook("sandbox", "evt_dup", "pay_1", "PAYMENT_CONFIRMED", payload, validSig);
        assertThat(processed).isFalse();
        verify(wallet, never()).credit(any(Long.class), any(), anyString(), anyString());
    }

    @Test
    void privacyServiceMasksPiiProperly() {
        assertThat(PrivacyService.maskEmail("motorista@projetoev.com.br")).isEqualTo("m***@projetoev.com.br");
        assertThat(PrivacyService.maskPhone("+5511999991234")).isEqualTo("***1234");
    }

    @Test
    void receiptServiceGeneratesValidPdfAndPtBrEmailBody() {
        var dsl = mock(DSLContext.class);
        var wallet = mock(WalletService.class);
        var receiptService = new ReceiptService(dsl, wallet);

        var receipt = new ReceiptService.SessionReceipt(
            501,
            "EV-SP-001",
            "Shopping Paulista",
            Instant.parse("2026-12-30T15:00:00Z"),
            Instant.parse("2026-12-30T15:45:00Z"),
            18500L,
            new BigDecimal("35.15"),
            "BRL",
            "CALCULATED"
        );

        String email = receiptService.buildReceiptEmailBody(receipt);
        assertThat(email).contains("#501").contains("18.500 kWh").contains("R$ 35.15").contains("Shopping Paulista");

        byte[] pdf = receiptService.generateReceiptPdf(receipt);
        String pdfText = new String(pdf, StandardCharsets.ISO_8859_1);
        assertThat(pdfText).startsWith("%PDF-1.4").contains("PROJETO EV - RECIBO DE RECARGA").contains("%%EOF");
    }
}

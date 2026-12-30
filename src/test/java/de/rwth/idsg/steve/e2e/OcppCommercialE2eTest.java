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
package de.rwth.idsg.steve.e2e;

import de.rwth.idsg.steve.billing.BillingCalculator;
import de.rwth.idsg.steve.config.OcppChannelReadinessGuard;
import de.rwth.idsg.steve.customer.CreditAwareAuthTagService;
import de.rwth.idsg.steve.customer.CustomerChargingService;
import de.rwth.idsg.steve.customer.WalletService;
import de.rwth.idsg.steve.identity.DriverJwtService;
import de.rwth.idsg.steve.observability.OcppMetricsService;
import de.rwth.idsg.steve.payment.SandboxPaymentGateway;
import de.rwth.idsg.steve.report.ReceiptService;
import de.rwth.idsg.steve.service.AuthTagServiceLocal;
import de.rwth.idsg.steve.service.RemoteChargingCommands;
import de.rwth.idsg.steve.service.dto.AuthTagContext;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import ocpp.cs._2015._10.AuthorizationStatus;
import ocpp.cs._2015._10.IdTagInfo;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Automated end-to-end commercial OCPP lifecycle test suite for CI (B-11):
 * Readiness -> Driver JWT -> Pix Top-up -> Credit-aware Authorize -> RemoteStart ->
 * MeterValues/Stop -> OcppTransactionFinalized -> BillingCalculator -> PDF Receipt -> Orphan Reconciliation.
 */
class OcppCommercialE2eTest {

    @Test
    void fullCommercialOcppChargingLifecycleFromDriverJwtToPdfReceipt() {
        // 1. OCPP channel readiness (B-25) & metrics (B-10)
        var readiness = new OcppChannelReadinessGuard();
        readiness.start();
        assertThat(readiness.isRunning()).isTrue();
        assertThat(readiness.awaitReady(Duration.ofSeconds(1))).isTrue();

        var metricsRegistry = new SimpleMeterRegistry();
        var metrics = new OcppMetricsService(metricsRegistry);
        metrics.setConnectedStations(1);

        // 2. Driver JWT authentication (C-02)
        var jwt = new DriverJwtService();
        jwt.setSecret("e2e-driver-jwt-secret-with-at-least-32-bytes-length!");
        String accessToken = jwt.issueAccessToken(42L, 1L);
        var claims = jwt.verifyAccessToken(accessToken).orElseThrow();
        assertThat(claims.accountId()).isEqualTo(42L);

        // 3. Pix Top-Up & HMAC Webhook verification (C-07)
        var gateway = new SandboxPaymentGateway();
        gateway.setWebhookSecret("e2e-payment-webhook-secret-32bytes!");
        var topUp = gateway.createCharge("pay_e2e_1", new BigDecimal("50.00"), "BRL", "PIX", null);
        assertThat(topUp.pixQrCode()).contains("50.00");
        String webhookPayload = "{\"eventId\":\"evt_e2e_1\",\"paymentId\":\"pay_e2e_1\",\"eventType\":\"PAYMENT_CONFIRMED\"}";
        assertThat(gateway.verifyWebhookSignature(webhookPayload, gateway.computeSignature(webhookPayload))).isTrue();

        // 4. Credit-aware OCPP Authorize (C-06)
        var baseAuth = mock(AuthTagServiceLocal.class);
        var wallet = mock(WalletService.class);
        var dsl = mock(DSLContext.class);
        when(baseAuth.decideStatus("TAG-E2E", AuthTagContext.StationStartTx, "EV-SP-001", 1))
            .thenReturn(new IdTagInfo().withStatus(AuthorizationStatus.ACCEPTED));

        Record custRec = mock(Record.class);
        when(custRec.get("customer_id", Long.class)).thenReturn(42L);
        when(dsl.fetchOne(anyString(), eq("TAG-E2E"))).thenReturn(custRec);

        var creditAuth = new CreditAwareAuthTagService(baseAuth, wallet, dsl);
        when(wallet.hasSufficientBalance(42L, new BigDecimal("5.00"))).thenReturn(false);
        assertThat(creditAuth.decideStatus("TAG-E2E", AuthTagContext.StationStartTx, "EV-SP-001", 1).getStatus())
            .isEqualTo(AuthorizationStatus.BLOCKED);

        // Funded after Pix confirmation -> ACCEPTED
        when(wallet.hasSufficientBalance(42L, new BigDecimal("5.00"))).thenReturn(true);
        assertThat(creditAuth.decideStatus("TAG-E2E", AuthTagContext.StationStartTx, "EV-SP-001", 1).getStatus())
            .isEqualTo(AuthorizationStatus.ACCEPTED);

        // 5. RemoteStart via CustomerChargingService -> RemoteChargingCommands (B-06 p.2 + C-06)
        var remote = mock(RemoteChargingCommands.class);
        Record tagRec = mock(Record.class);
        when(tagRec.get("id_tag", String.class)).thenReturn("TAG-E2E");
        when(dsl.fetchOne(anyString(), eq(42L))).thenReturn(tagRec);
        UUID startTask = UUID.randomUUID();
        when(remote.startRemote("EV-SP-001", 1, "TAG-E2E")).thenReturn(startTask);

        var chargingSvc = new CustomerChargingService(wallet, remote, dsl);
        var handle = chargingSvc.requestStart(42L, "EV-SP-001", 1);
        assertThat(handle.commandTaskUuid()).isEqualTo(startTask);

        // 6. Transaction finalized (B-06) + Billing calculation (C-05)
        Instant startedAt = Instant.parse("2026-12-30T18:00:00Z");
        Instant stoppedAt = Instant.parse("2026-12-30T18:30:00Z");
        var finalized = new OcppTransactionFinalized(
            9001,
            "EV-SP-001",
            1,
            "TAG-E2E",
            startedAt,
            stoppedAt,
            15000L, // 15.000 kWh
            OcppTransactionFinalized.AuthorizationOutcome.ACCEPTED,
            OcppTransactionFinalized.ClosureType.STATION,
            "Local",
            false,
            1
        );
        var tariff = new BillingCalculator.TariffSnapshot(
            1L, "Tarifa Padrao", "BRL",
            new BigDecimal("2.00"), new BigDecimal("0.00"), new BigDecimal("2.50"), BigDecimal.ZERO
        );
        var calc = BillingCalculator.calculate(finalized, tariff);
        assertThat(calc.status()).isEqualTo(BillingCalculator.ChargeStatus.CALCULATED);
        assertThat(calc.totalAmount()).isEqualByComparingTo("32.50"); // 15 kWh * 2.00 + 2.50 fee

        metrics.recordOcppMessage("1.6", "ws", "StopTransaction", "ok", Duration.ofMillis(18));
        assertThat(metricsRegistry.get("steve_ocpp_messages_total")
            .tag("action", "StopTransaction").counter().count()).isEqualTo(1.0);

        // 7. Receipt PDF & pt-BR email generation (D-10)
        var receiptSvc = new ReceiptService(dsl, wallet);
        var receipt = new ReceiptService.SessionReceipt(
            9001, "EV-SP-001", "Estacao Paulista", startedAt, stoppedAt,
            15000L, calc.totalAmount(), "BRL", calc.status().name()
        );
        byte[] pdf = receiptSvc.generateReceiptPdf(receipt);
        assertThat(new String(pdf, StandardCharsets.ISO_8859_1))
            .startsWith("%PDF-1.4")
            .contains("BRL 32.50")
            .contains("%%EOF");
        assertThat(receiptSvc.buildReceiptEmailBody(receipt)).contains("15.000 kWh").contains("R$ 32.50");
    }

    @Test
    void orphanTransactionReconciliationRecalculatesOnLateStopRevision() {
        Instant start = Instant.parse("2026-12-30T19:00:00Z");
        Instant orphanClose = Instant.parse("2026-12-30T20:00:00Z");
        var tariff = new BillingCalculator.TariffSnapshot(
            1L, "Tarifa Padrao", "BRL",
            new BigDecimal("2.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO
        );

        // Revision 1: auto-orphan with unknown energy -> NEEDS_REVIEW (never zero)
        var rev1 = new OcppTransactionFinalized(
            9002, "EV-SP-001", 1, "TAG-E2E", start, orphanClose, null,
            OcppTransactionFinalized.AuthorizationOutcome.ACCEPTED,
            OcppTransactionFinalized.ClosureType.AUTO_ORPHAN,
            null, true, 1
        );
        assertThat(BillingCalculator.calculate(rev1, tariff).status())
            .isEqualTo(BillingCalculator.ChargeStatus.NEEDS_REVIEW);

        // Revision 2: late StopTransaction arrives with exact 10 kWh -> CALCULATED R$ 20.00
        var rev2 = new OcppTransactionFinalized(
            9002, "EV-SP-001", 1, "TAG-E2E", start, orphanClose, 10000L,
            OcppTransactionFinalized.AuthorizationOutcome.ACCEPTED,
            OcppTransactionFinalized.ClosureType.LATE_STOP_CORRECTION,
            "Local", false, 2
        );
        var calc2 = BillingCalculator.calculate(rev2, tariff);
        assertThat(calc2.status()).isEqualTo(BillingCalculator.ChargeStatus.CALCULATED);
        assertThat(calc2.totalAmount()).isEqualByComparingTo("20.00");
    }
}

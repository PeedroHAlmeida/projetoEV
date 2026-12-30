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

import de.rwth.idsg.steve.notification.channel.OperationalAlertService;
import de.rwth.idsg.steve.report.AdvancedSlaReportService;
import de.rwth.idsg.steve.web.realtime.RealtimeEventStreamController;
import de.rwth.idsg.steve.webhook.OutboundWebhookService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for Etapa 2.4: D-14 (SSE Realtime), D-15 (HMAC Webhooks),
 * D-16 (Multichannel Alerts), and D-17 (Advanced SLA & Accounting Export).
 */
class Etapa24RealtimeWebhooksSlaTest {

    @Test
    void realtimeSseRegistersSubscriber() {
        var controller = new RealtimeEventStreamController();
        var emitter = controller.subscribe();
        assertThat(emitter).isNotNull();
        assertThat(controller.activeSubscribers()).isEqualTo(1);
    }

    @Test
    void outboundWebhookSignsVerifiesAndComputesExponentialBackoff() {
        var webhooks = new OutboundWebhookService();
        String secret = "partner-webhook-secret-123";
        String payload = "{\"event\":\"transaction.finalized\",\"transactionPk\":42}";
        String sig = webhooks.signPayload(secret, payload);

        assertThat(webhooks.verifySignature(secret, payload, sig)).isTrue();
        assertThat(webhooks.verifySignature(secret, payload, "tampered")).isFalse();
        assertThat(webhooks.backoffSeconds(1)).isEqualTo(15L);
        assertThat(webhooks.backoffSeconds(2)).isEqualTo(30L);
        assertThat(webhooks.backoffSeconds(3)).isEqualTo(60L);
    }

    @Test
    void operationalAlertsGenerateClearPtBrTemplates() {
        var alerts = new OperationalAlertService();
        assertThat(alerts.stationOfflineAlert("EV-SP-001", "timeout")).contains("EV-SP-001").contains("offline");
        assertThat(alerts.connectorFaultedAlert("EV-SP-001", 2, "GroundFailure")).contains("conector 2");
        assertThat(alerts.certificateExpiringAlert("EV-SP-001", 15)).contains("15 dia(s)");
        assertThat(alerts.chargingFinishedDriverMessage(101, "24.50")).contains("R$ 24.50");
    }

    @Test
    void advancedSlaReportComputesUptimeAndExportsAccountingCsv() {
        var sla = new AdvancedSlaReportService();
        assertThat(sla.calculateUptimePercent(86400, 864)).isEqualByComparingTo("99.00");

        String csv = sla.exportAccountingCsv(List.of(
            new AdvancedSlaReportService.AccountingRow(100, "EV-SP-001", "2026-12-30", new BigDecimal("32.5"), "BRL")
        ));
        assertThat(csv).contains("transaction_pk,charge_box_id,date_utc,amount_brl,currency")
            .contains("100,EV-SP-001,2026-12-30,32.50,BRL");
    }
}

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

import de.rwth.idsg.steve.report.BiWarehouseExportService;
import de.rwth.idsg.steve.report.PredictiveMaintenanceService;
import de.rwth.idsg.steve.tenant.WhiteLabelService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for Etapa 3.3: D-21 (BI Warehouse Export), D-25 (Predictive Maintenance),
 * and D-23 (White-label Multi-tenant Branding).
 */
class Etapa33BiPredictiveWhitelabelTest {

    @Test
    void biWarehouseExportsStarSchemaJsonLines() {
        var bi = new BiWarehouseExportService();
        String jsonl = bi.exportFactsAsJsonLines(List.of(
            new BiWarehouseExportService.FactChargingSession(
                1L, 501, "EV-SP-001", 15000L, new BigDecimal("30.00"), Instant.parse("2026-12-30T22:00:00Z")
            )
        ));
        assertThat(jsonl).contains("\"transactionPk\":501").contains("\"revenueBrl\":\"30.00\"");
    }

    @Test
    void predictiveMaintenanceFlagsHighRiskStationsForPreventiveTickets() {
        var pm = new PredictiveMaintenanceService();
        var high = pm.evaluateStation("EV-FAULTY-1", 4, 2, 1);
        assertThat(high.riskLevel()).isEqualTo(PredictiveMaintenanceService.RiskLevel.HIGH);
        assertThat(high.openTicket()).isTrue();

        var low = pm.evaluateStation("EV-HEALTHY-1", 0, 1, 0);
        assertThat(low.riskLevel()).isEqualTo(PredictiveMaintenanceService.RiskLevel.LOW);
        assertThat(low.openTicket()).isFalse();
    }

    @Test
    void whiteLabelServiceIsolatesBrandThemesPerTenant() {
        var wl = new WhiteLabelService();
        wl.saveTheme(new WhiteLabelService.BrandTheme(2L, "Energia Verde", "ev.verdecarga.com.br", null, "#22c55e", "#14532d"));

        assertThat(wl.getTheme(1L).brandName()).isEqualTo("Projeto EV");
        assertThat(wl.getTheme(2L).brandName()).isEqualTo("Energia Verde");
        assertThat(wl.getTheme(2L).toCssVariables()).contains("--brand-primary: #22c55e");
    }
}

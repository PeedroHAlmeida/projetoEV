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
import de.rwth.idsg.steve.billing.DynamicPricingEngine;
import de.rwth.idsg.steve.billing.OpenAdrSiteLimitProvider;
import de.rwth.idsg.steve.ocpi.OcpiCpoService;
import de.rwth.idsg.steve.payment.PaymentSplitService;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for Etapa 3.2: C-19 (OCPI 2.2.1), C-21 (OpenADR SiteLimitProvider),
 * C-20 (Dynamic Pricing), and C-22 (Payment Split).
 */
class Etapa32OcpiEnergySplitTest {

    @Test
    void ocpiCpoBuildsVersionsEndpointsAndCdr() {
        var ocpi = new OcpiCpoService();
        assertThat(ocpi.supportedVersions("https://csms.projetoev.com.br")).hasSize(1);
        assertThat(ocpi.cpoEndpoints("https://csms.projetoev.com.br")).hasSize(7);

        var tx = new OcppTransactionFinalized(
            801, "EV-SP-001", 1, "TAG-OCPI",
            Instant.parse("2026-12-30T21:00:00Z"),
            Instant.parse("2026-12-30T21:30:00Z"),
            12500L, OcppTransactionFinalized.AuthorizationOutcome.ACCEPTED,
            OcppTransactionFinalized.ClosureType.STATION, "Local", false, 1
        );
        var cdr = ocpi.buildCdr("BR", "PEV", tx, new BigDecimal("25.00"));
        assertThat(cdr.id()).isEqualTo("CDR-801-R1");
        assertThat(cdr.totalEnergyKwh()).isEqualByComparingTo("12.500");
        assertThat(cdr.totalCostExclVat()).isEqualByComparingTo("25.00");
    }

    @Test
    void openAdrSiteLimitProviderAppliesDemandResponseShedding() {
        var provider = new OpenAdrSiteLimitProvider();
        Instant now = Instant.parse("2026-12-30T21:00:00Z");
        provider.registerSignal(1L, 100_000L, 2, now.plusSeconds(3600));

        var limit = provider.currentLimit(1L, now.plusSeconds(60)).orElseThrow();
        assertThat(limit.maxPowerWatts()).isEqualTo(50_000L);
        assertThat(limit.source()).isEqualTo("OPENADR_LEVEL_2");
        assertThat(provider.currentLimit(1L, now.plusSeconds(3601))).isEmpty();
    }

    @Test
    void dynamicPricingRespectsOccupancySurgeAndGuardrails() {
        var engine = new DynamicPricingEngine();
        BigDecimal high = engine.computeDynamicKwhPrice(
            new BigDecimal("2.00"), 1.0, new BigDecimal("1.20"),
            new BigDecimal("1.50"), new BigDecimal("3.00")
        );
        assertThat(high).isEqualByComparingTo("3.00"); // capped at maxPriceBrl

        BigDecimal normal = engine.computeDynamicKwhPrice(
            new BigDecimal("2.00"), 0.5, BigDecimal.ONE,
            new BigDecimal("1.50"), new BigDecimal("3.00")
        );
        assertThat(normal).isEqualByComparingTo("2.30"); // +15% surge
    }

    @Test
    void paymentSplitReconcilesExactCentsAndRejectsInvalidPercentages() {
        var splitSvc = new PaymentSplitService();
        var split = splitSvc.calculateSplit(
            new BigDecimal("100.00"),
            new BigDecimal("20.00"),
            new BigDecimal("70.00"),
            new BigDecimal("10.00")
        );
        assertThat(split.operatorShareBrl().add(split.siteOwnerShareBrl()).add(split.resellerShareBrl()))
            .isEqualByComparingTo("100.00");
        assertThat(split.siteOwnerShareBrl()).isEqualByComparingTo("70.00");

        assertThatThrownBy(() -> splitSvc.calculateSplit(
            new BigDecimal("100.00"), new BigDecimal("50"), new BigDecimal("30"), new BigDecimal("10")
        )).isInstanceOf(SteveException.BadRequest.class);
    }
}

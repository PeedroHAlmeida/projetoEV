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

import de.rwth.idsg.steve.ocpp.campaign.FleetCampaignService;
import de.rwth.idsg.steve.ocpp.datatransfer.DataTransferRegistry;
import de.rwth.idsg.steve.service.energy.PowerAndSocNormalizer;
import de.rwth.idsg.steve.smartcharging.DynamicLoadBalancer;
import ocpp.cs._2015._10.DataTransferResponse;
import ocpp.cs._2015._10.DataTransferStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for Etapa 2.3 OCPP advanced modules: B-12, B-13, B-14, B-15, B-17, B-18, B-24.
 */
class Etapa23OcppAdvancedTest {

    @Test
    void dynamicLoadBalancerNeverExceedsSiteLimitAcrossThreeConnectors() {
        var lb = new DynamicLoadBalancer();
        var connectors = List.of(
            new DynamicLoadBalancer.ActiveConnectorLoad("CP-1#1", 22000, 2),
            new DynamicLoadBalancer.ActiveConnectorLoad("CP-1#2", 22000, 1),
            new DynamicLoadBalancer.ActiveConnectorLoad("CP-2#1", 11000, 1)
        );

        var equal = lb.allocateEqual(30000, connectors);
        long equalSum = equal.values().stream().mapToLong(Long::longValue).sum();
        assertThat(equalSum).isLessThanOrEqualTo(30000);

        var priority = lb.allocateByPriority(30000, connectors);
        long prioSum = priority.values().stream().mapToLong(Long::longValue).sum();
        assertThat(prioSum).isLessThanOrEqualTo(30000);
        assertThat(priority.get("CP-1#1")).isGreaterThan(priority.get("CP-1#2"));
        assertThat(lb.safeOfflineFallbackWatts(30000, 3)).isEqualTo(10000);
    }

    @Test
    void fleetCampaignRespectsMaintenanceWindowParallelismAndDetectsConfigDrift() {
        var campaign = new FleetCampaignService();
        assertThat(campaign.isWithinMaintenanceWindow(2, 5, Instant.parse("2026-12-30T03:30:00Z"))).isTrue();
        assertThat(campaign.isWithinMaintenanceWindow(2, 5, Instant.parse("2026-12-30T14:00:00Z"))).isFalse();

        var batch = campaign.selectNextBatch(List.of("CP-1", "CP-2", "CP-3", "CP-4"), 2, 4);
        assertThat(batch).containsExactly("CP-1", "CP-2");

        var drift = campaign.detectConfigDrift(
            Map.of("HeartbeatInterval", "60", "MeterValueSampleInterval", "30"),
            Map.of("HeartbeatInterval", "60", "MeterValueSampleInterval", "120")
        );
        assertThat(drift).containsOnlyKeys("MeterValueSampleInterval");
    }

    @Test
    void managedPkiTracksExpiryAndRevocation() {
        var pki = new ManagedPkiService();
        Instant now = Instant.parse("2026-12-30T20:00:00Z");
        assertThat(pki.requiresRenewal(now.plusSeconds(86400L * 10), now)).isTrue();
        assertThat(pki.requiresRenewal(now.plusSeconds(86400L * 90), now)).isFalse();

        pki.revokeCertificate("AB12CD34");
        assertThat(pki.isRevoked("ab12cd34")).isTrue();
    }

    @Test
    void dataRetentionHonorsFiscalMinimumFloor() {
        var retention = new OcppDataRetentionService();
        Instant now = Instant.parse("2026-12-30T20:00:00Z");
        // Even if configured to 30 days, FINANCIAL_TRANSACTIONS must stay >= 5 years (1825 days)
        Instant fiscalCutoff = retention.calculateCutoff("FINANCIAL_TRANSACTIONS", 30, now);
        Instant telemetryCutoff = retention.calculateCutoff("METER_VALUES", 365, now);
        assertThat(fiscalCutoff).isBefore(telemetryCutoff);
    }

    @Test
    void powerAndSocNormalizerHandlesKwPerPhaseAndRejectsInvalidValues() {
        assertThat(PowerAndSocNormalizer.normalizePowerToWatts("7.4", "kW")).contains(7400L);
        assertThat(PowerAndSocNormalizer.normalizePowerToWatts("3680", "W")).contains(3680L);
        assertThat(PowerAndSocNormalizer.normalizePowerToWatts("-10", "W")).isEmpty();
        assertThat(PowerAndSocNormalizer.sumPerPhaseWatts(List.of(2300L, 2300L, 2300L))).contains(6900L);
        assertThat(PowerAndSocNormalizer.normalizeSocPercent("82.4")).contains(82);
        assertThat(PowerAndSocNormalizer.normalizeSocPercent("150")).isEmpty();
    }

    @Test
    void dataTransferRegistryRoutesVendorHandlersAndReturnsOcppStatuses() {
        var registry = new DataTransferRegistry();
        registry.register("Intelbras", "TariffDisplay",
            data -> new DataTransferResponse().withStatus(DataTransferStatus.ACCEPTED).withData("OK:" + data));

        assertThat(registry.dispatch("Intelbras", "TariffDisplay", "R$2.00").getStatus())
            .isEqualTo(DataTransferStatus.ACCEPTED);
        assertThat(registry.dispatch("Intelbras", "UnknownMsg", "").getStatus())
            .isEqualTo(DataTransferStatus.UNKNOWN_MESSAGE_ID);
        assertThat(registry.dispatch("UnknownVendor", "X", "").getStatus())
            .isEqualTo(DataTransferStatus.UNKNOWN_VENDOR_ID);
    }
}

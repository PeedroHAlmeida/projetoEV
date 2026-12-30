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

import de.rwth.idsg.steve.ocpp.cluster.DistributedSessionRouter;
import de.rwth.idsg.steve.ocpp.ocpp201.Ocpp201TransactionAdapter;
import de.rwth.idsg.steve.ocpp.ocpp201.PlugAndChargeService;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit & capacity tests for Etapa 3.1: B-20 (Horizontal Cluster), B-21 (OCPP 2.0.1),
 * B-22 (ISO 15118 Plug & Charge), and B-23 (10,000-station routing capacity).
 */
class Etapa31ScaleOcpp201Test {

    @Test
    void distributedSessionRouterHandles10000StationsAndNodeFailover() {
        var router = new DistributedSessionRouter();
        for (int i = 0; i < 10_000; i++) {
            String node = "node-" + (i % 3);
            router.bindSession("CP-" + i, node);
        }
        assertThat(router.totalBoundStations()).isEqualTo(10_000);
        assertThat(router.isLocalNode("CP-0", "node-0")).isTrue();
        assertThat(router.resolveOwnerNode("CP-1")).contains("node-1");

        // Failover node-1: only node-1 sessions evicted; node-0 and node-2 stay intact
        router.markNodeDown("node-1");
        assertThat(router.resolveOwnerNode("CP-1")).isEmpty();
        assertThat(router.resolveOwnerNode("CP-0")).contains("node-0");
        assertThat(router.resolveOwnerNode("CP-2")).contains("node-2");
    }

    @Test
    void ocpp201AdapterMapsEndedTransactionEventToUnifiedContract() {
        var adapter = new Ocpp201TransactionAdapter();
        Instant t0 = Instant.parse("2026-12-30T21:00:00Z");
        Instant t1 = Instant.parse("2026-12-30T21:40:00Z");

        var started = new Ocpp201TransactionAdapter.TransactionEvent201(
            Ocpp201TransactionAdapter.EventType.STARTED, 301, "EV201-01", 1, 1, "EMAID-1", t0, t0, null, null, true
        );
        assertThat(adapter.handleTransactionEvent(started)).isEmpty();

        var ended = new Ocpp201TransactionAdapter.TransactionEvent201(
            Ocpp201TransactionAdapter.EventType.ENDED, 301, "EV201-01", 1, 1, "EMAID-1", t0, t1, 22_400L, "EVDisconnected", true
        );
        var finalized = adapter.handleTransactionEvent(ended).orElseThrow();
        assertThat(finalized.transactionPk()).isEqualTo(301);
        assertThat(finalized.energyWh()).isEqualTo(22_400L);
        assertThat(finalized.needsReview()).isFalse();
    }

    @Test
    void plugAndChargeValidatesEmaidAndRequiresValidV2gChain() {
        var pnc = new PlugAndChargeService();
        String emaid = "BR-PEV-C12345678-9";
        pnc.enrollContract(emaid, 77L);

        assertThat(pnc.authorizeContract(emaid, true)).contains(77L);
        assertThat(pnc.authorizeContract(emaid, false)).isEmpty();
        assertThat(pnc.isValidEmaid("INVALID")).isFalse();
    }
}

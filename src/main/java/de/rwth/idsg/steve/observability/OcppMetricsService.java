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
package de.rwth.idsg.steve.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Micrometer/Prometheus OCPP metrics and structured MDC logging helper (B-10).
 * Keeps metric tag cardinality strictly bounded (no idTag or transactionPk labels).
 */
@Service
public class OcppMetricsService {

    public static final String MDC_CHARGE_BOX_ID = "chargeBoxId";

    private final MeterRegistry meterRegistry;
    private final AtomicInteger connectedStations = new AtomicInteger(0);
    private final AtomicInteger pendingTasks = new AtomicInteger(0);

    public OcppMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        meterRegistry.gauge("steve_ocpp_stations_connected", connectedStations);
        meterRegistry.gauge("steve_ocpp_tasks_pending", pendingTasks);
    }

    public void setConnectedStations(int count) {
        connectedStations.set(Math.max(0, count));
    }

    public void setPendingTasks(int count) {
        pendingTasks.set(Math.max(0, count));
    }

    public void recordOcppMessage(String version, String transport, String action, String status, Duration elapsed) {
        Counter.builder("steve_ocpp_messages_total")
            .description("Total OCPP messages processed by version, transport, action and status")
            .tag("version", safeTag(version))
            .tag("transport", safeTag(transport))
            .tag("action", safeTag(action))
            .tag("status", safeTag(status))
            .register(meterRegistry)
            .increment();

        if (elapsed != null && !elapsed.isNegative()) {
            Timer.builder("steve_ocpp_message_duration_seconds")
                .description("OCPP message processing latency")
                .tag("action", safeTag(action))
                .register(meterRegistry)
                .record(elapsed);
        }
    }

    public static void runWithChargeBoxMdc(String chargeBoxId, Runnable action) {
        if (chargeBoxId != null && !chargeBoxId.isBlank()) {
            MDC.put(MDC_CHARGE_BOX_ID, chargeBoxId);
        }
        try {
            action.run();
        } finally {
            MDC.remove(MDC_CHARGE_BOX_ID);
        }
    }

    private static String safeTag(String value) {
        return (value == null || value.isBlank()) ? "unknown" : value;
    }
}

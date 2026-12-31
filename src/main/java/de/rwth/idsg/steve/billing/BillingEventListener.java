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
package de.rwth.idsg.steve.billing;

import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

/**
 * Asynchronous listener wiring {@link OcppTransactionFinalized} to {@link BillingCalculator}
 * and idempotent persistence in {@code charging_session_charge} (C-05 / AUD-004).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BillingEventListener {

    private static final BillingCalculator.TariffSnapshot DEFAULT_TARIFF = new BillingCalculator.TariffSnapshot(
        null, "Tarifa Padrao", "BRL",
        new BigDecimal("2.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO
    );

    private final DSLContext dsl;
    private final ObjectMapper objectMapper;

    @Async
    @EventListener
    public void onTransactionFinalized(OcppTransactionFinalized event) {
        try {
            Record existing = dsl.fetchOne(
                "SELECT charge_id FROM charging_session_charge WHERE transaction_pk = ? AND revision = ?",
                event.transactionPk(),
                event.revision()
            );
            if (existing != null) {
                return;
            }
            var result = BillingCalculator.calculate(event, DEFAULT_TARIFF);
            String snapshotJson = objectMapper.writeValueAsString(DEFAULT_TARIFF);
            dsl.execute(
                "INSERT INTO charging_session_charge (tenant_id, transaction_pk, revision, tariff_id, "
                    + "tariff_snapshot_json, energy_wh, duration_seconds, total_amount, currency, status) "
                    + "VALUES (1, ?, ?, NULL, ?, ?, ?, ?, 'BRL', ?)",
                event.transactionPk(),
                event.revision(),
                snapshotJson,
                event.energyWh(),
                result.durationSeconds(),
                result.totalAmount(),
                result.status().name()
            );
            log.info("Persisted charging_session_charge txPk={} rev={} status={} amount={}",
                event.transactionPk(), event.revision(), result.status(), result.totalAmount());
        } catch (Exception ex) {
            // AGENTS.md 4.9: Internal billing error must never break OCPP response path
            log.error("Failed to calculate/persist billing for txPk={} rev={}",
                event.transactionPk(), event.revision(), ex);
        }
    }
}

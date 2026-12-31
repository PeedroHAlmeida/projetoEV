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

import de.rwth.idsg.steve.observability.OcppMetricsService;
import de.rwth.idsg.steve.service.notification.OcppTransactionEnded;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

/**
 * Bridges OCPP transaction closure ({@link OcppTransactionEnded} and orphan closure) to
 * {@link OcppTransactionFinalizedPublisher} so billing, SSE, and metrics fire end-to-end (AF-003).
 *
 * <p>Shielded against all internal errors so OCPP protocol responses can never break (AGENTS.md 4.9).</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OcppTransactionFinalizationCoordinator {

    private final DSLContext dsl;
    private final OcppTransactionFinalizedPublisher publisher;
    private final ObjectProvider<OcppMetricsService> metricsProvider;

    @EventListener
    public void onTransactionEnded(OcppTransactionEnded event) {
        if (event == null || event.getParams() == null) {
            return;
        }
        publishFinalizedTransaction(
            event.getParams().getTransactionId(),
            OcppTransactionFinalized.ClosureType.STATION
        );
    }

    public void publishFinalizedTransaction(int transactionPk, OcppTransactionFinalized.ClosureType closure) {
        Instant t0 = Instant.now();
        try {
            Record rec = dsl.fetchOne(
                "SELECT ts.transaction_pk, e.charge_box_id, e.evse_id AS connector_id, ts.id_tag, "
                    + "ts.start_timestamp, st.stop_timestamp, st.stop_reason, "
                    + "te.energy_wh, te.review_reasons, te.revision AS energy_revision, "
                    + "ta.auth_status "
                    + "FROM transaction_start ts "
                    + "JOIN evse e ON e.evse_pk = ts.evse_pk "
                    + "LEFT JOIN transaction_stop st ON st.transaction_pk = ts.transaction_pk "
                    + "LEFT JOIN transaction_energy te ON te.transaction_pk = ts.transaction_pk "
                    + "LEFT JOIN transaction_authorization ta ON ta.transaction_pk = ts.transaction_pk "
                    + "WHERE ts.transaction_pk = ? "
                    + "ORDER BY st.event_timestamp DESC LIMIT 1",
                transactionPk
            );
            if (rec == null) {
                log.warn("Cannot publish OcppTransactionFinalized: transactionPk={} not found", transactionPk);
                return;
            }
            Timestamp startTs = rec.get("start_timestamp", Timestamp.class);
            Timestamp stopTs = rec.get("stop_timestamp", Timestamp.class);
            Instant startedAt = startTs == null ? Instant.now() : startTs.toInstant();
            Instant stoppedAt = stopTs == null ? Instant.now() : stopTs.toInstant();

            Long energyWh = rec.get("energy_wh", Long.class);
            String reviewReasons = rec.get("review_reasons", String.class);
            boolean needsReview = (energyWh == null)
                || (reviewReasons != null && !reviewReasons.isBlank() && !"[]".equals(reviewReasons.trim()));

            Integer energyRevision = rec.get("energy_revision", Integer.class);
            int revision = Math.max(publisher.nextRevision(transactionPk), energyRevision == null ? 1 : energyRevision);

            String chargeBoxId = rec.get("charge_box_id", String.class);
            Integer connectorId = rec.get("connector_id", Integer.class);
            String idTag = rec.get("id_tag", String.class);
            String stopReason = rec.get("stop_reason", String.class);
            OcppTransactionFinalized.AuthorizationOutcome authOutcome =
                parseAuthOutcome(rec.get("auth_status", String.class));

            OcppTransactionFinalized finalized = new OcppTransactionFinalized(
                transactionPk,
                chargeBoxId,
                connectorId == null ? 0 : Math.max(0, connectorId),
                idTag == null ? "" : idTag,
                startedAt,
                stoppedAt,
                energyWh,
                authOutcome,
                closure == null ? OcppTransactionFinalized.ClosureType.STATION : closure,
                stopReason,
                needsReview,
                revision
            );
            publisher.publishSafely(finalized);

            OcppMetricsService metrics = metricsProvider.getIfAvailable();
            if (metrics != null) {
                metrics.recordOcppMessage("1.6", "internal", "TransactionFinalized", "ok",
                    Duration.between(t0, Instant.now()));
            }
        } catch (Exception ex) {
            // AGENTS.md 4.9: Never fail the OCPP transaction stop flow
            log.error("Failed preparing OcppTransactionFinalized for transactionPk={}", transactionPk, ex);
        }
    }

    private static OcppTransactionFinalized.AuthorizationOutcome parseAuthOutcome(String raw) {
        if (raw == null || raw.isBlank()) {
            return OcppTransactionFinalized.AuthorizationOutcome.UNKNOWN;
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "ACCEPTED" -> OcppTransactionFinalized.AuthorizationOutcome.ACCEPTED;
            case "INVALID" -> OcppTransactionFinalized.AuthorizationOutcome.INVALID;
            case "BLOCKED" -> OcppTransactionFinalized.AuthorizationOutcome.BLOCKED;
            case "EXPIRED" -> OcppTransactionFinalized.AuthorizationOutcome.EXPIRED;
            case "CONCURRENT_TX", "CONCURRENTTX" -> OcppTransactionFinalized.AuthorizationOutcome.CONCURRENT_TX;
            default -> OcppTransactionFinalized.AuthorizationOutcome.UNKNOWN;
        };
    }
}

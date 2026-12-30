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
package de.rwth.idsg.steve.ocpp.ocpp201;

import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

/**
 * OCPP 2.0.1 JSON TransactionEvent adapter mapping EVSE sessions to the unified
 * {@link OcppTransactionFinalized} domain contract (B-21).
 */
@Service
public class Ocpp201TransactionAdapter {

    public enum EventType {
        STARTED, UPDATED, ENDED
    }

    public record TransactionEvent201(
        EventType eventType,
        int transactionPk,
        String chargeBoxId,
        int evseId,
        int connectorId,
        String idToken,
        Instant startedAt,
        Instant timestamp,
        Long totalEnergyWh,
        String stoppedReason,
        boolean authorized
    ) {
    }

    public Optional<OcppTransactionFinalized> handleTransactionEvent(TransactionEvent201 event) {
        if (event == null || event.eventType() != EventType.ENDED) {
            return Optional.empty();
        }
        boolean needsReview = (event.totalEnergyWh() == null || event.totalEnergyWh() < 0);
        Long safeEnergy = needsReview ? null : event.totalEnergyWh();
        var authOutcome = event.authorized()
            ? OcppTransactionFinalized.AuthorizationOutcome.ACCEPTED
            : OcppTransactionFinalized.AuthorizationOutcome.INVALID;

        return Optional.of(new OcppTransactionFinalized(
            event.transactionPk(),
            event.chargeBoxId(),
            Math.max(0, event.connectorId()),
            event.idToken(),
            event.startedAt(),
            event.timestamp(),
            safeEnergy,
            authOutcome,
            OcppTransactionFinalized.ClosureType.STATION,
            event.stoppedReason(),
            needsReview,
            1
        ));
    }
}

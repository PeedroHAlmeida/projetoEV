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
package de.rwth.idsg.steve.service.notification;

import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.Objects;

/**
 * The data of a finished transaction, to be used for billing and reports.
 * <p>
 * <b>Not published yet:</b> this is the contract only, the implementation is part 2 of task B-06.
 * <p>
 * Rules for consumers:
 * <ul>
 * <li>Bill automatically only if {@code energyWh} is not null <b>and</b> {@code needsReview} is false.</li>
 * <li>The same transaction can be published again with a higher {@code revision}. Be idempotent on
 *     {@code transactionPk + revision}, and recalculate when the revision increases.</li>
 * <li>Published after the database commit, as an in-memory Spring event: it is lost if the server stops between
 *     the commit and the listener.</li>
 * <li>Listen with {@code @EventListener} and {@code @Async}. Do not use {@code @TransactionalEventListener}: there
 *     is no Spring transaction around the publication, so the listener would silently not be called.</li>
 * </ul>
 *
 * @param startedAt start time reported by the station
 * @param stoppedAt stop time. Can be before {@code startedAt} if the clock of the station is wrong
 * @param energyWh null if unknown, which is not the same as zero. A value can still be suspicious, see
 *                 {@code needsReview}
 * @param stopReason null if none was reported (OCPP 1.2 and 1.5 do not send one)
 * @param needsReview true if a person has to check the transaction
 * @param revision starts at 1
 */
public record OcppTransactionFinalized(int transactionPk,
                                       String chargeBoxId,
                                       int connectorId,
                                       String idTag,
                                       Instant startedAt,
                                       Instant stoppedAt,
                                       @Nullable Long energyWh,
                                       AuthorizationOutcome authorization,
                                       ClosureType closure,
                                       @Nullable String stopReason,
                                       boolean needsReview,
                                       int revision) {

    public OcppTransactionFinalized {
        if (transactionPk <= 0) {
            throw new IllegalArgumentException("transactionPk must be positive");
        }
        if (chargeBoxId == null || chargeBoxId.isBlank()) {
            throw new IllegalArgumentException("chargeBoxId must not be blank");
        }
        if (connectorId < 0) {
            throw new IllegalArgumentException("connectorId must not be negative");
        }
        Objects.requireNonNull(idTag, "idTag");
        Objects.requireNonNull(startedAt, "startedAt");
        Objects.requireNonNull(stoppedAt, "stoppedAt");
        if (energyWh != null && energyWh < 0) {
            throw new IllegalArgumentException("energyWh must not be negative");
        }
        Objects.requireNonNull(authorization, "authorization");
        Objects.requireNonNull(closure, "closure");
        if (revision < 1) {
            throw new IllegalArgumentException("revision must be at least 1");
        }
    }

    public enum AuthorizationOutcome {
        ACCEPTED,
        INVALID,
        BLOCKED,
        EXPIRED,
        CONCURRENT_TX,
        UNKNOWN
    }

    public enum ClosureType {
        STATION,
        MANUAL,
        AUTO_ORPHAN,
        LATE_STOP_CORRECTION
    }
}

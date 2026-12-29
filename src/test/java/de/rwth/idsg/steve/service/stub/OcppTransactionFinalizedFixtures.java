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
package de.rwth.idsg.steve.service.stub;

import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized.AuthorizationOutcome;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized.ClosureType;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;

/**
 * Fixed events to test listeners, by calling them directly or with an {@code ApplicationEventPublisher}.
 */
public final class OcppTransactionFinalizedFixtures {

    private static final int TRANSACTION_PK = 1;
    private static final Instant STARTED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant STOPPED_AT = Instant.parse("2026-01-01T11:00:00Z");

    private OcppTransactionFinalizedFixtures() {
    }

    public static OcppTransactionFinalized billable() {
        return event(10_000L, ClosureType.STATION, false, 1);
    }

    public static OcppTransactionFinalized unknownEnergy() {
        return event(null, ClosureType.MANUAL, true, 1);
    }

    public static OcppTransactionFinalized needsReview() {
        return event(10_000L, ClosureType.STATION, true, 1);
    }

    /**
     * Correction of {@link #billable()}
     */
    public static OcppTransactionFinalized correction() {
        return event(12_000L, ClosureType.LATE_STOP_CORRECTION, false, 2);
    }

    private static OcppTransactionFinalized event(@Nullable Long energyWh, ClosureType closure, boolean needsReview,
                                                  int revision) {
        return new OcppTransactionFinalized(TRANSACTION_PK, StubChargePointStatusQuery.CHARGE_BOX_ID, 1, "TAG-STUB",
            STARTED_AT, STOPPED_AT, energyWh, AuthorizationOutcome.ACCEPTED, closure, null, needsReview, revision);
    }
}

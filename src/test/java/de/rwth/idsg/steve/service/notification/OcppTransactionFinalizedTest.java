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

import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized.AuthorizationOutcome;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized.ClosureType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.Instant;

public class OcppTransactionFinalizedTest {

    private static final Instant STARTED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant STOPPED_AT = Instant.parse("2026-01-01T11:00:00Z");

    private int transactionPk = 1;
    private String chargeBoxId = "CB-1";
    private int connectorId = 1;
    private String idTag = "TAG";
    private Instant startedAt = STARTED_AT;
    private Instant stoppedAt = STOPPED_AT;
    private Long energyWh = 100L;
    private AuthorizationOutcome authorization = AuthorizationOutcome.ACCEPTED;
    private ClosureType closure = ClosureType.STATION;
    private int revision = 1;

    @Test
    public void acceptsValidValues() {
        Assertions.assertDoesNotThrow(this::create);
    }

    @Test
    public void acceptsUnknownEnergy() {
        energyWh = null;

        Assertions.assertNull(create().energyWh());
    }

    @Test
    public void acceptsBoundaryValues() {
        energyWh = 0L;
        connectorId = 0;

        Assertions.assertDoesNotThrow(this::create);
    }

    @Test
    public void acceptsStopBeforeStart() {
        startedAt = STOPPED_AT;
        stoppedAt = STARTED_AT;

        Assertions.assertDoesNotThrow(this::create);
    }

    @Test
    public void rejectsNonPositiveTransactionPk() {
        transactionPk = 0;
        assertIllegalArgument(this::create);
    }

    @Test
    public void rejectsMissingOrBlankChargeBoxId() {
        chargeBoxId = null;
        assertIllegalArgument(this::create);

        chargeBoxId = " ";
        assertIllegalArgument(this::create);
    }

    @Test
    public void rejectsNegativeConnectorId() {
        connectorId = -1;
        assertIllegalArgument(this::create);
    }

    @Test
    public void rejectsNegativeEnergy() {
        energyWh = -1L;
        assertIllegalArgument(this::create);
    }

    @Test
    public void rejectsRevisionBelowOne() {
        revision = 0;
        assertIllegalArgument(this::create);
    }

    @Test
    public void rejectsMissingIdTag() {
        idTag = null;
        assertMissing(this::create);
    }

    @Test
    public void rejectsMissingStartTime() {
        startedAt = null;
        assertMissing(this::create);
    }

    @Test
    public void rejectsMissingStopTime() {
        stoppedAt = null;
        assertMissing(this::create);
    }

    @Test
    public void rejectsMissingAuthorization() {
        authorization = null;
        assertMissing(this::create);
    }

    @Test
    public void rejectsMissingClosure() {
        closure = null;
        assertMissing(this::create);
    }

    private OcppTransactionFinalized create() {
        return new OcppTransactionFinalized(transactionPk, chargeBoxId, connectorId, idTag, startedAt, stoppedAt,
            energyWh, authorization, closure, null, false, revision);
    }

    private static void assertIllegalArgument(Executable executable) {
        Assertions.assertThrows(IllegalArgumentException.class, executable);
    }

    private static void assertMissing(Executable executable) {
        Assertions.assertThrows(NullPointerException.class, executable);
    }
}

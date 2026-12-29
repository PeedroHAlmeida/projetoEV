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

import de.rwth.idsg.steve.service.ChargePointStatusQuery;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Fake with one online station, for tests only. Use with {@code new} or {@code @Import}. It must stay without Spring
 * annotations, otherwise the component scan would add it to every application context test.
 */
public class StubChargePointStatusQuery implements ChargePointStatusQuery {

    public static final String CHARGE_BOX_ID = "CB-STUB-001";
    private static final Instant TIMESTAMP = Instant.parse("2026-01-01T10:00:00Z");

    @Override
    public Optional<StationStatus> getStation(String chargeBoxId) {
        return isOnline(chargeBoxId)
            ? Optional.of(new StationStatus(CHARGE_BOX_ID, true, TIMESTAMP))
            : Optional.empty();
    }

    @Override
    public List<ConnectorState> getConnectors(String chargeBoxId) {
        return isOnline(chargeBoxId)
            ? List.of(
                new ConnectorState(1, "Available", "NoError", TIMESTAMP),
                new ConnectorState(2, "Charging", "NoError", TIMESTAMP))
            : List.of();
    }

    @Override
    public boolean isOnline(String chargeBoxId) {
        return CHARGE_BOX_ID.equals(chargeBoxId);
    }
}

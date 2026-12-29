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

import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Read-only view of the current state of the stations.
 * <p>
 * <b>No implementation yet</b> (part 2 of task B-06): injecting this interface directly makes the application fail to
 * start. Until then, production code must use an {@code ObjectProvider} or a feature-flagged bean.
 */
public interface ChargePointStatusQuery {

    /**
     * @return empty if the station is unknown
     */
    Optional<StationStatus> getStation(String chargeBoxId);

    /**
     * Connector 0, if reported, stands for the station as a whole. Connectors that never reported a status are absent.
     *
     * @return empty if the station is unknown or nothing was reported
     */
    List<ConnectorState> getConnectors(String chargeBoxId);

    /**
     * @return false if the station is offline or unknown
     */
    boolean isOnline(String chargeBoxId);

    /**
     * @param lastHeartbeatAt null if no heartbeat was received
     */
    record StationStatus(String chargeBoxId, boolean online, @Nullable Instant lastHeartbeatAt) {
    }

    /**
     * @param status OCPP status as reported by the station, for ex. "Available", "Charging" or "Occupied" (1.5)
     */
    record ConnectorState(int connectorId,
                          @Nullable String status,
                          @Nullable String errorCode,
                          @Nullable Instant statusTimestamp) {
    }
}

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

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.service.RemoteChargingCommands;

import java.util.UUID;

/**
 * Fake with fixed data, for tests only. Use with {@code new} or {@code @Import}. It must stay without Spring
 * annotations, otherwise the component scan would add it to every application context test.
 */
public class StubRemoteChargingCommands implements RemoteChargingCommands {

    public static final UUID START_TASK_UUID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    public static final UUID STOP_TASK_UUID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private final CommandResult result;

    public StubRemoteChargingCommands() {
        this(new CommandResult(Status.ACCEPTED, null));
    }

    public StubRemoteChargingCommands(CommandResult result) {
        this.result = result;
    }

    @Override
    public UUID startRemote(String chargeBoxId, int connectorId, String idTag) {
        return START_TASK_UUID;
    }

    @Override
    public UUID stopRemote(String chargeBoxId, int transactionId) {
        return STOP_TASK_UUID;
    }

    @Override
    public CommandResult getResult(UUID taskUuid) {
        if (START_TASK_UUID.equals(taskUuid) || STOP_TASK_UUID.equals(taskUuid)) {
            return result;
        }
        throw new SteveException.NotFound("There is no task with taskUuid '%s'", taskUuid);
    }
}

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

import de.rwth.idsg.steve.SteveException;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Starts and stops charging sessions remotely, without exposing OCPP tasks. Commands are asynchronous: they return
 * the id of a task, whose result is polled with {@link #getResult(UUID)}.
 * <p>
 * <b>No implementation yet</b> (part 2 of task B-06): injecting this interface directly makes the application fail to
 * start. Until then, production code must use an {@code ObjectProvider} or a feature-flagged bean.
 */
public interface RemoteChargingCommands {

    /**
     * @param connectorId 0 lets the station choose the connector
     * @throws SteveException.BadRequest if the station is not eligible or the idTag is not authorized
     */
    UUID startRemote(String chargeBoxId, int connectorId, String idTag);

    /**
     * @param transactionId the primary key of the transaction ({@code transactionPk})
     * @throws SteveException.BadRequest if the station is not eligible or the transaction is not active at it
     */
    UUID stopRemote(String chargeBoxId, int transactionId);

    /**
     * @throws SteveException.NotFound if the task is unknown. Tasks are only kept in memory
     */
    CommandResult getResult(UUID taskUuid);

    /**
     * @param message details, typically of an {@link Status#ERROR}. Not meant to be shown to end users as is
     */
    record CommandResult(Status status, @Nullable String message) {
    }

    enum Status {
        PENDING,
        /**
         * The station accepted the command. It does <b>not</b> mean that charging has started or stopped.
         */
        ACCEPTED,
        REJECTED,
        ERROR
    }
}

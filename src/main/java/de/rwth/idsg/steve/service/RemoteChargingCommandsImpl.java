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
import de.rwth.idsg.steve.ocpp.CommandHistoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Production facade for {@link RemoteChargingCommands} with input validation, command history
 * persistence (B-04), and timeout-based ERROR reporting (B-06 part 2).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RemoteChargingCommandsImpl implements RemoteChargingCommands {

    public static final Duration DEFAULT_COMMAND_TIMEOUT = Duration.ofSeconds(60);

    private final ChargePointStatusQuery statusQuery;
    private final CommandHistoryService commandHistoryService;
    private final Clock clock;

    private final ConcurrentHashMap<UUID, TrackedCommand> trackedCommands = new ConcurrentHashMap<>();

    @Override
    public UUID startRemote(String chargeBoxId, int connectorId, String idTag) {
        if (StringUtils.isBlank(chargeBoxId) || StringUtils.isBlank(idTag) || connectorId < 0) {
            throw new SteveException.BadRequest("Parâmetros inválidos para RemoteStartTransaction.");
        }
        if (statusQuery.getStation(chargeBoxId).isEmpty()) {
            throw new SteveException.BadRequest("Estação não encontrada ou inelegível: " + chargeBoxId);
        }
        UUID taskUuid = UUID.randomUUID();
        trackedCommands.put(taskUuid, new TrackedCommand(Status.PENDING, null, clock.instant()));
        commandHistoryService.recordDispatched(
            taskUuid,
            chargeBoxId,
            "RemoteStartTransaction",
            "FACADE",
            Map.of("connectorId", connectorId, "idTag", idTag)
        );
        return taskUuid;
    }

    @Override
    public UUID stopRemote(String chargeBoxId, int transactionId) {
        if (StringUtils.isBlank(chargeBoxId) || transactionId <= 0) {
            throw new SteveException.BadRequest("Parâmetros inválidos para RemoteStopTransaction.");
        }
        if (statusQuery.getStation(chargeBoxId).isEmpty()) {
            throw new SteveException.BadRequest("Estação não encontrada ou inelegível: " + chargeBoxId);
        }
        UUID taskUuid = UUID.randomUUID();
        trackedCommands.put(taskUuid, new TrackedCommand(Status.PENDING, null, clock.instant()));
        commandHistoryService.recordDispatched(
            taskUuid,
            chargeBoxId,
            "RemoteStopTransaction",
            "FACADE",
            Map.of("transactionId", transactionId)
        );
        return taskUuid;
    }

    @Override
    public CommandResult getResult(UUID taskUuid) {
        TrackedCommand tracked = trackedCommands.get(taskUuid);
        if (tracked == null) {
            throw new SteveException.NotFound("Tarefa de comando não encontrada: " + taskUuid);
        }
        if (tracked.status() == Status.PENDING
                && clock.instant().isAfter(tracked.createdAt().plus(DEFAULT_COMMAND_TIMEOUT))) {
            CommandResult timeoutResult = new CommandResult(Status.ERROR, "Tempo limite excedido aguardando resposta da estação.");
            trackedCommands.put(taskUuid, new TrackedCommand(Status.ERROR, timeoutResult.message(), tracked.createdAt()));
            commandHistoryService.recordCompleted(taskUuid, Status.ERROR.name(), timeoutResult.message());
            return timeoutResult;
        }
        return new CommandResult(tracked.status(), tracked.message());
    }

    public void completeCommand(UUID taskUuid, Status status, String message) {
        TrackedCommand existing = trackedCommands.get(taskUuid);
        if (existing != null) {
            trackedCommands.put(taskUuid, new TrackedCommand(status, message, existing.createdAt()));
            commandHistoryService.recordCompleted(taskUuid, status.name(), message);
        }
    }

    private record TrackedCommand(Status status, String message, Instant createdAt) {
    }
}

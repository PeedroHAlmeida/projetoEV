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

import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized.AuthorizationOutcome;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ocpp.cs._2015._10.AuthorizationStatus;
import ocpp.cs._2015._10.IdTagInfo;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * Persists OCPP StartTransaction authorization status and optionally schedules RemoteStop
 * for unauthorized transactions (B-03). Never throws into the OCPP protocol path.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionAuthorizationService {

    private static final Set<AuthorizationOutcome> STOP_ELIGIBLE = EnumSet.of(
        AuthorizationOutcome.INVALID,
        AuthorizationOutcome.BLOCKED,
        AuthorizationOutcome.EXPIRED
    );

    private final TransactionAuthorizationRepository repository;
    private final TransactionAuthorizationProperties properties;
    private final ObjectProvider<RemoteChargingCommands> remoteChargingCommandsProvider;
    private final TaskScheduler taskScheduler;

    public AuthorizationOutcome recordAndHandle(
            int transactionPk,
            String chargeBoxId,
            IdTagInfo idTagInfo,
            boolean validationHasErrors) {

        AuthorizationOutcome outcome = mapOutcome(idTagInfo == null ? null : idTagInfo.getStatus());

        try {
            repository.upsert(transactionPk, outcome, validationHasErrors);
        } catch (RuntimeException e) {
            log.error(
                "Failed to persist transaction authorization: transactionPk={}, chargeBoxId={}, outcome={}",
                transactionPk, chargeBoxId, outcome, e
            );
        }

        if (properties.isStopUnauthorizedTransactions() && STOP_ELIGIBLE.contains(outcome)) {
            scheduleRemoteStop(transactionPk, chargeBoxId, outcome);
        }

        return outcome;
    }

    public Optional<AuthorizationOutcome> findOutcome(int transactionPk) {
        return repository.findOutcome(transactionPk);
    }

    public static AuthorizationOutcome mapOutcome(AuthorizationStatus status) {
        if (status == null) {
            return AuthorizationOutcome.UNKNOWN;
        }
        return switch (status) {
            case ACCEPTED -> AuthorizationOutcome.ACCEPTED;
            case INVALID -> AuthorizationOutcome.INVALID;
            case BLOCKED -> AuthorizationOutcome.BLOCKED;
            case EXPIRED -> AuthorizationOutcome.EXPIRED;
            case CONCURRENT_TX -> AuthorizationOutcome.CONCURRENT_TX;
        };
    }

    private void scheduleRemoteStop(int transactionPk, String chargeBoxId, AuthorizationOutcome outcome) {
        RemoteChargingCommands commands = remoteChargingCommandsProvider.getIfAvailable();
        if (commands == null) {
            log.warn(
                "stop-unauthorized-transactions enabled but RemoteChargingCommands bean is unavailable: "
                    + "transactionPk={}, chargeBoxId={}, outcome={}",
                transactionPk, chargeBoxId, outcome
            );
            return;
        }
        try {
            taskScheduler.schedule(() -> {
                try {
                    commands.stopRemote(chargeBoxId, transactionPk);
                    log.info(
                        "Scheduled RemoteStop for unauthorized transaction: transactionPk={}, chargeBoxId={}, outcome={}",
                        transactionPk, chargeBoxId, outcome
                    );
                } catch (RuntimeException ex) {
                    log.warn(
                        "Failed to execute RemoteStop for unauthorized transaction: transactionPk={}, chargeBoxId={}",
                        transactionPk, chargeBoxId, ex
                    );
                }
            }, Instant.now());
        } catch (RuntimeException ex) {
            log.warn(
                "Failed to schedule RemoteStop task: transactionPk={}, chargeBoxId={}",
                transactionPk, chargeBoxId, ex
            );
        }
    }
}

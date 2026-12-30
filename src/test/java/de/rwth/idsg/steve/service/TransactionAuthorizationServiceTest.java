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
import ocpp.cs._2015._10.AuthorizationStatus;
import ocpp.cs._2015._10.IdTagInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.TaskScheduler;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for B-03 unauthorized transaction tracking and optional RemoteStop.
 */
public class TransactionAuthorizationServiceTest {

    private TransactionAuthorizationRepository repository;
    private TransactionAuthorizationProperties properties;
    private ObjectProvider<RemoteChargingCommands> commandsProvider;
    private RemoteChargingCommands commands;
    private TaskScheduler taskScheduler;
    private TransactionAuthorizationService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    public void setUp() {
        repository = mock(TransactionAuthorizationRepository.class);
        properties = new TransactionAuthorizationProperties();
        commandsProvider = mock(ObjectProvider.class);
        commands = mock(RemoteChargingCommands.class);
        taskScheduler = mock(TaskScheduler.class);
        when(commandsProvider.getIfAvailable()).thenReturn(commands);
        when(commands.stopRemote(any(), any(Integer.class))).thenReturn(UUID.randomUUID());
        doAnswer(inv -> {
            Runnable r = inv.getArgument(0);
            r.run();
            return null;
        }).when(taskScheduler).schedule(any(Runnable.class), any(Instant.class));

        service = new TransactionAuthorizationService(repository, properties, commandsProvider, taskScheduler);
    }

    @Test
    public void recordsEveryAuthorizationStatusAccurately() {
        for (AuthorizationStatus status : AuthorizationStatus.values()) {
            AuthorizationOutcome outcome = service.recordAndHandle(
                100 + status.ordinal(),
                "EV-SP-001",
                new IdTagInfo().withStatus(status),
                false
            );
            assertThat(outcome.name()).isEqualTo(status.name());
            verify(repository).upsert(100 + status.ordinal(), outcome, false);
        }
        verify(commands, never()).stopRemote(any(), any(Integer.class));
    }

    @Test
    public void schedulesRemoteStopOnlyWhenFeatureFlagEnabledAndTagUnauthorized() {
        properties.setStopUnauthorizedTransactions(true);

        service.recordAndHandle(201, "EV-SP-001", new IdTagInfo().withStatus(AuthorizationStatus.ACCEPTED), false);
        service.recordAndHandle(202, "EV-SP-001", new IdTagInfo().withStatus(AuthorizationStatus.CONCURRENT_TX), false);
        verify(commands, never()).stopRemote(any(), any(Integer.class));

        service.recordAndHandle(203, "EV-SP-001", new IdTagInfo().withStatus(AuthorizationStatus.BLOCKED), true);
        verify(commands).stopRemote("EV-SP-001", 203);
    }

    @Test
    public void internalPersistenceFailureNeverThrowsIntoOcppFlow() {
        doThrow(new RuntimeException("DB hiccup")).when(repository).upsert(any(Integer.class), any(), any(Boolean.class));

        AuthorizationOutcome outcome = service.recordAndHandle(
            301, "EV-SP-001", new IdTagInfo().withStatus(AuthorizationStatus.INVALID), false
        );

        assertThat(outcome).isEqualTo(AuthorizationOutcome.INVALID);
    }
}

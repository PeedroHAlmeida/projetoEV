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
import de.rwth.idsg.steve.config.OcppChannelReadinessGuard;
import de.rwth.idsg.steve.ocpp.CommandHistorySanitizer;
import de.rwth.idsg.steve.ocpp.CommandHistoryService;
import de.rwth.idsg.steve.service.ChargePointStatusQuery.StationStatus;
import de.rwth.idsg.steve.service.RemoteChargingCommands.CommandResult;
import de.rwth.idsg.steve.service.RemoteChargingCommands.Status;
import de.rwth.idsg.steve.service.StationAvailabilityService.OfflineInterval;
import de.rwth.idsg.steve.service.notification.OcppStationAvailabilityChanged;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized.AuthorizationOutcome;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized.ClosureType;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for Etapa 1.2 OCPP Core tasks: B-04, B-06 p.2, B-07 and B-25.
 */
public class Etapa12OcppCoreTest {

    @Test
    public void commandHistorySanitizerRedactsSecretsRecursively() {
        Map<String, Object> sanitized = CommandHistorySanitizer.sanitize(Map.of(
            "connectorId", 1,
            "AuthorizationKey", "SuperSecret123",
            "nested", Map.of("basicAuthPassword", "topsecret", "heartbeatInterval", 300)
        ));

        assertThat(sanitized.get("connectorId")).isEqualTo(1);
        assertThat(sanitized.get("AuthorizationKey")).isEqualTo(CommandHistorySanitizer.REDACTED);
        @SuppressWarnings("unchecked")
        Map<String, Object> nested = (Map<String, Object>) sanitized.get("nested");
        assertThat(nested.get("basicAuthPassword")).isEqualTo(CommandHistorySanitizer.REDACTED);
        assertThat(nested.get("heartbeatInterval")).isEqualTo(300);
    }

    @Test
    public void availabilityServicePublishesOnlyOnStateTransitionAndCalculatesUptime() {
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        Instant now = Instant.parse("2026-12-30T15:00:00Z");
        StationAvailabilityService service = new StationAvailabilityService(publisher, Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.recordState("EV-SP-001", true, "WS_CONNECTED")).isTrue();
        assertThat(service.recordState("EV-SP-001", true, "WS_CONNECTED")).isFalse();
        assertThat(service.recordState("EV-SP-001", false, "PING_TIMEOUT")).isTrue();
        verify(publisher, times(2)).publishEvent(any(OcppStationAvailabilityChanged.class));

        Instant from = Instant.parse("2026-12-30T00:00:00Z");
        Instant to = Instant.parse("2026-12-30T10:00:00Z");
        BigDecimal uptime = StationAvailabilityService.calculateUptimePercent(
            from, to, List.of(new OfflineInterval(Instant.parse("2026-12-30T02:00:00Z"), Instant.parse("2026-12-30T04:00:00Z")))
        );
        assertThat(uptime).isEqualByComparingTo("80.00");
    }

    @Test
    public void remoteChargingCommandsValidatesStationAndReturnsErrorOnTimeout() {
        ChargePointStatusQuery statusQuery = mock(ChargePointStatusQuery.class);
        CommandHistoryService history = mock(CommandHistoryService.class);
        Instant t0 = Instant.parse("2026-12-30T15:00:00Z");
        final Instant[] currentTime = { t0 };
        Clock mutableClock = new Clock() {
            @Override
            public ZoneOffset getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return currentTime[0];
            }
        };

        when(statusQuery.getStation("EV-SP-001")).thenReturn(Optional.of(new StationStatus("EV-SP-001", true, t0)));
        when(statusQuery.getStation("UNKNOWN")).thenReturn(Optional.empty());

        RemoteChargingCommandsImpl facade = new RemoteChargingCommandsImpl(statusQuery, history, mutableClock);

        assertThatThrownBy(() -> facade.startRemote("UNKNOWN", 1, "RFID-1"))
            .isInstanceOf(SteveException.BadRequest.class);

        UUID taskId = facade.startRemote("EV-SP-001", 1, "RFID-1");
        assertThat(facade.getResult(taskId).status()).isEqualTo(Status.PENDING);

        currentTime[0] = t0.plusSeconds(120);
        CommandResult timedOut = facade.getResult(taskId);
        assertThat(timedOut.status()).isEqualTo(Status.ERROR);
    }

    @Test
    public void finalizedPublisherIncrementsRevisionAndShieldsListenerFailures() {
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        doThrow(new RuntimeException("Downstream billing failure")).when(publisher).publishEvent(any());

        OcppTransactionFinalizedPublisher safePublisher = new OcppTransactionFinalizedPublisher(publisher);
        int rev1 = safePublisher.nextRevision(900);
        int rev2 = safePublisher.nextRevision(900);
        assertThat(rev1).isEqualTo(1);
        assertThat(rev2).isEqualTo(2);

        OcppTransactionFinalized event = new OcppTransactionFinalized(
            900, "EV-SP-001", 1, "RFID-1",
            Instant.parse("2026-12-30T10:00:00Z"),
            Instant.parse("2026-12-30T11:00:00Z"),
            15_000L, AuthorizationOutcome.ACCEPTED, ClosureType.STATION, "Local", false, rev2
        );
        safePublisher.publishSafely(event);
    }

    @Test
    public void channelReadinessGuardUnblocksBurstAfterLifecycleStart() {
        OcppChannelReadinessGuard guard = new OcppChannelReadinessGuard();
        assertThat(guard.isRunning()).isFalse();
        assertThat(guard.awaitReady(Duration.ofMillis(20))).isFalse();

        guard.start();
        assertThat(guard.isRunning()).isTrue();
        assertThat(guard.awaitReady(Duration.ofMillis(50))).isTrue();
    }
}

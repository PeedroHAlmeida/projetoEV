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

import de.rwth.idsg.steve.service.OrphanTransactionRepository.LastMeterReading;
import de.rwth.idsg.steve.service.OrphanTransactionRepository.OpenTransactionCandidate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for B-05 orphan transaction closure, late-stop reconciliation, and recalculation bounds.
 */
public class OrphanTransactionServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-30T15:00:00Z");

    private OrphanTransactionRepository repository;
    private OrphanTransactionProperties properties;
    private OrphanTransactionService service;

    @BeforeEach
    public void setUp() {
        repository = mock(OrphanTransactionRepository.class);
        properties = new OrphanTransactionProperties();
        service = new OrphanTransactionService(repository, properties, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    public void doesNothingWhenFeatureFlagDisabled() {
        assertThat(service.closeOrphanTransactions()).isEqualTo(0);
        verify(repository, never()).findOpenTransactionsStartedBefore(any());
    }

    @Test
    public void closesOrphanUsingLatestMeterValueAndIsIdempotent() {
        properties.setEnabled(true);
        Instant startTs = NOW.minus(Duration.ofHours(60));
        Instant meterTs = NOW.minus(Duration.ofHours(58));
        when(repository.findOpenTransactionsStartedBefore(NOW.minus(Duration.ofHours(48))))
            .thenReturn(List.of(new OpenTransactionCandidate(501, "EV-SP-001", "1000", startTs)));
        when(repository.findLatestEnergyReading(501))
            .thenReturn(Optional.of(new LastMeterReading("14500", meterTs)));
        when(repository.closeAsAutoOrphanIfStillOpen(501, meterTs, "14500", OrphanTransactionService.REASON_MAX_DURATION))
            .thenReturn(true, false);

        assertThat(service.closeOrphanTransactions()).isEqualTo(1);
        assertThat(service.closeOrphanTransactions()).isEqualTo(0);
    }

    @Test
    public void reconcilesLateStopAndEnforcesLateRecalculationLimits() {
        when(repository.isAutoOrphanClosed(501)).thenReturn(true);
        assertThat(service.reconcileLateStopIfOrphan(501, "EV-SP-001")).isTrue();
        verify(repository).markLateStopReconciled(eq(501));

        Instant withinWindow = NOW.minus(Duration.ofDays(2));
        Instant outsideWindow = NOW.minus(Duration.ofDays(10));
        assertThat(service.isEligibleForLateRecalculation(withinWindow, 10)).isTrue();
        assertThat(service.isEligibleForLateRecalculation(withinWindow, 50)).isFalse();
        assertThat(service.isEligibleForLateRecalculation(outsideWindow, 0)).isFalse();
    }
}

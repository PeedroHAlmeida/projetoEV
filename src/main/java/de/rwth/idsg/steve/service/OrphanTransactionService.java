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
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Scheduled detection and idempotent closure of orphan OCPP transactions, plus late-stop
 * reconciliation and late meter-value recalculation bounds (B-05 / AF-003).
 */
@Slf4j
@Service
public class OrphanTransactionService {

    public static final String REASON_MAX_DURATION = "MAX_DURATION";

    private final OrphanTransactionRepository repository;
    private final OrphanTransactionProperties properties;
    private final Clock clock;
    private final ObjectProvider<OcppTransactionFinalizationCoordinator> finalizationCoordinatorProvider;

    @Autowired
    public OrphanTransactionService(
            OrphanTransactionRepository repository,
            OrphanTransactionProperties properties,
            Clock clock,
            ObjectProvider<OcppTransactionFinalizationCoordinator> finalizationCoordinatorProvider) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
        this.finalizationCoordinatorProvider = finalizationCoordinatorProvider;
    }

    public OrphanTransactionService(
            OrphanTransactionRepository repository,
            OrphanTransactionProperties properties,
            Clock clock) {
        this(repository, properties, clock, null);
    }

    @Scheduled(fixedDelayString = "${steve.ocpp.orphan-transactions.check-interval-ms:300000}")
    public int closeOrphanTransactions() {
        if (!properties.isEnabled()) {
            return 0;
        }
        Instant now = clock.instant();
        Instant cutoff = now.minus(Duration.ofHours(properties.getMaxDurationHours()));
        List<OpenTransactionCandidate> candidates = repository.findOpenTransactionsStartedBefore(cutoff);

        int closedCount = 0;
        for (OpenTransactionCandidate candidate : candidates) {
            try {
                Optional<LastMeterReading> latest = repository.findLatestEnergyReading(candidate.transactionPk());
                String stopValue = latest.map(LastMeterReading::value)
                    .orElse(candidate.startValue() != null ? candidate.startValue() : "0");
                Instant stopTs = latest.map(LastMeterReading::timestamp)
                    .filter(ts -> ts != null)
                    .orElse(now);

                boolean closed = repository.closeAsAutoOrphanIfStillOpen(
                    candidate.transactionPk(),
                    stopTs,
                    stopValue,
                    REASON_MAX_DURATION
                );
                if (closed) {
                    closedCount++;
                    log.info(
                        "Closed orphan transaction automatically: transactionPk={}, chargeBoxId={}, reason={}",
                        candidate.transactionPk(), candidate.chargeBoxId(), REASON_MAX_DURATION
                    );
                    OcppTransactionFinalizationCoordinator coordinator = finalizationCoordinatorProvider == null
                        ? null
                        : finalizationCoordinatorProvider.getIfAvailable();
                    if (coordinator != null) {
                        coordinator.publishFinalizedTransaction(
                            candidate.transactionPk(),
                            OcppTransactionFinalized.ClosureType.AUTO_ORPHAN
                        );
                    }
                }
            } catch (RuntimeException ex) {
                log.error(
                    "Failed closing orphan transaction: transactionPk={}, chargeBoxId={}",
                    candidate.transactionPk(), candidate.chargeBoxId(), ex
                );
            }
        }
        return closedCount;
    }

    public boolean reconcileLateStopIfOrphan(int transactionPk, String chargeBoxId) {
        if (!repository.isAutoOrphanClosed(transactionPk)) {
            return false;
        }
        repository.markLateStopReconciled(transactionPk);
        log.info(
            "Reconciled late StopTransaction for previously auto-closed orphan: transactionPk={}, chargeBoxId={}",
            transactionPk, chargeBoxId
        );
        return true;
    }

    public boolean isEligibleForLateRecalculation(Instant stoppedAt, int lateReadingsProcessed) {
        if (stoppedAt == null) {
            return false;
        }
        if (lateReadingsProcessed >= properties.getMaxLateMeterValuesForRecalc()) {
            return false;
        }
        Instant deadline = stoppedAt.plus(Duration.ofDays(properties.getLateRecalcWindowDays()));
        return !clock.instant().isAfter(deadline);
    }
}

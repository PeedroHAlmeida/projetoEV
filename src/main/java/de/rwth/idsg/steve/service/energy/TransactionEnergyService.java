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
package de.rwth.idsg.steve.service.energy;

import de.rwth.idsg.steve.repository.TransactionEnergyRepository;
import de.rwth.idsg.steve.repository.TransactionEnergyRepository.Snapshot;
import de.rwth.idsg.steve.repository.dto.EnergyReviewReason;
import de.rwth.idsg.steve.repository.dto.EnergySource;
import de.rwth.idsg.steve.repository.dto.TransactionEnergy;
import jooq.steve.db.enums.TransactionStopEventActor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Keeps the persisted energy of transactions up to date. The methods never throw: a failure here must not change
 * how a station message or a manual stop is handled.
 */
@Slf4j
@Service
@EnableConfigurationProperties(TransactionEnergyProperties.class)
public class TransactionEnergyService {

    private final TransactionEnergyRepository repository;
    private final TransactionEnergyCalculator calculator;

    public TransactionEnergyService(TransactionEnergyRepository repository, TransactionEnergyProperties properties) {
        this.repository = repository;
        this.calculator = new TransactionEnergyCalculator(properties);
    }

    /**
     * To be called when a transaction was stopped, or new data arrived for a stopped one. Idempotent.
     */
    public void recalculate(int transactionPk) {
        update(transactionPk, this::calculate);
    }

    /**
     * A StopTransaction was not accepted. Open and manually stopped transactions are flagged for review, because the
     * station disagrees with what we know. The result of a transaction stopped by the station is not altered: this is
     * usually a repeated message.
     */
    public void onRejectedStop(int transactionPk) {
        update(transactionPk, snapshot -> {
            if (!isStopped(snapshot)) {
                return Optional.of(new TransactionEnergy(transactionPk, null, EnergySource.NONE,
                    Set.of(EnergyReviewReason.REJECTED_STOP), 0));
            }
            if (isStoppedManually(snapshot)) {
                return calculate(snapshot, EnergyReviewReason.REJECTED_STOP);
            }
            return snapshot.current() == null ? calculate(snapshot) : Optional.empty();
        });
    }

    private void update(int transactionPk, Function<Snapshot, Optional<TransactionEnergy>> calculation) {
        try {
            repository.update(transactionPk, calculation);
        } catch (Exception e) {
            log.error("Failed to calculate the energy of transaction {}", transactionPk, e);
        }
    }

    private Optional<TransactionEnergy> calculate(Snapshot snapshot, EnergyReviewReason... additionalReasons) {
        if (!isStopped(snapshot)) {
            return Optional.empty();
        }

        var tx = snapshot.transaction();
        var result = calculator.calculate(tx, snapshot.nextTransactionStart(), snapshot.meterValues());
        var current = snapshot.current();

        var reasons = EnumSet.noneOf(EnergyReviewReason.class);
        reasons.addAll(result.reviewReasons());
        reasons.addAll(Arrays.asList(additionalReasons));

        // a stop accepted later from the station settles a rejected one, a manual stop does not
        if (current != null && isStoppedManually(snapshot)
                && current.reviewReasons().contains(EnergyReviewReason.REJECTED_STOP)) {
            reasons.add(EnergyReviewReason.REJECTED_STOP);
        }

        int revision = 1;
        if (current != null && current.revision() > 0) {
            // a review flag of a finalized transaction is only removed by a person, never by new data
            reasons.addAll(current.reviewReasons());

            boolean sameEnergy = Objects.equals(current.energyWh(), result.energyWh());
            if (!sameEnergy && isStoppedManually(snapshot)) {
                reasons.add(EnergyReviewReason.LATE_DATA_CHANGED);
            }

            boolean unchanged = sameEnergy
                && current.needsReview() == !reasons.isEmpty();
            revision = unchanged ? current.revision() : current.revision() + 1;
        }

        return Optional.of(new TransactionEnergy(tx.getTransactionPk(), result.energyWh(), result.source(),
            reasons, revision));
    }

    private static boolean isStoppedManually(Snapshot snapshot) {
        return isStopped(snapshot) && snapshot.transaction().getStopEventActor() == TransactionStopEventActor.manual;
    }

    private static boolean isStopped(Snapshot snapshot) {
        var tx = snapshot.transaction();
        return tx.getStopTimestamp() != null && tx.getStopValue() != null;
    }
}

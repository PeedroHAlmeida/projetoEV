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
package de.rwth.idsg.steve.repository.impl;

import com.google.common.base.Splitter;
import de.rwth.idsg.steve.repository.TransactionEnergyRepository;
import de.rwth.idsg.steve.repository.dto.EnergyReviewReason;
import de.rwth.idsg.steve.repository.dto.EnergySource;
import de.rwth.idsg.steve.repository.dto.TransactionDetails;
import de.rwth.idsg.steve.repository.dto.TransactionEnergy;
import jooq.steve.db.enums.TransactionStopEventActor;
import jooq.steve.db.tables.records.ConnectorMeterValueRecord;
import jooq.steve.db.tables.records.TransactionRecord;
import jooq.steve.db.tables.records.TransactionStartRecord;
import lombok.RequiredArgsConstructor;
import ocpp.cs._2015._10.Measurand;
import org.joda.time.DateTime;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static jooq.steve.db.tables.ConnectorMeterValue.CONNECTOR_METER_VALUE;
import static jooq.steve.db.tables.Transaction.TRANSACTION;
import static jooq.steve.db.tables.TransactionEnergy.TRANSACTION_ENERGY;
import static jooq.steve.db.tables.TransactionStart.TRANSACTION_START;

@Repository
@RequiredArgsConstructor
public class TransactionEnergyRepositoryImpl implements TransactionEnergyRepository {

    private final DSLContext ctx;

    @Override
    public void update(int transactionPk, Function<Snapshot, Optional<TransactionEnergy>> calculation) {
        ctx.transaction(configuration -> {
            DSLContext tx = DSL.using(configuration);

            // Lock the parent row, which always exists, before reading anything else
            var locked = tx.select(TRANSACTION_START.TRANSACTION_PK)
                .from(TRANSACTION_START)
                .where(TRANSACTION_START.TRANSACTION_PK.eq(transactionPk))
                .forUpdate()
                .fetchOne();

            if (locked == null) {
                return;
            }

            TransactionRecord transaction = tx.selectFrom(TRANSACTION)
                .where(TRANSACTION.TRANSACTION_PK.eq(transactionPk))
                .fetchAny();

            TransactionStartRecord next = tx.selectFrom(TRANSACTION_START)
                .where(TRANSACTION_START.EVSE_PK.eq(transaction.getEvsePk()))
                .and(TRANSACTION_START.START_TIMESTAMP.gt(transaction.getStartTimestamp()))
                .orderBy(TRANSACTION_START.START_TIMESTAMP)
                .limit(1)
                .fetchOne();

            var snapshot = new Snapshot(transaction, next, getMeterValues(tx, transaction, next),
                find(tx, transactionPk).orElse(null));

            calculation.apply(snapshot).ifPresent(energy -> save(tx, energy));
        });
    }

    @Override
    public Optional<TransactionEnergy> find(int transactionPk) {
        return find(ctx, transactionPk);
    }

    private static Optional<TransactionEnergy> find(DSLContext ctx, int transactionPk) {
        return ctx.selectFrom(TRANSACTION_ENERGY)
            .where(TRANSACTION_ENERGY.TRANSACTION_PK.eq(transactionPk))
            .fetchOptional()
            .map(r -> new TransactionEnergy(
                r.getTransactionPk(),
                r.getEnergyWh(),
                EnergySource.valueOf(r.getSource()),
                toReasons(r.getReviewReasons()),
                r.getRevision()));
    }

    private static void save(DSLContext ctx, TransactionEnergy energy) {
        var record = ctx.newRecord(TRANSACTION_ENERGY)
            .setTransactionPk(energy.transactionPk())
            .setEnergyWh(energy.energyWh())
            .setSource(energy.source().name())
            .setNeedsReview(energy.needsReview())
            .setReviewReasons(energy.needsReview()
                ? energy.reviewReasons().stream().map(Enum::name).collect(Collectors.joining(","))
                : null)
            .setRevision(energy.revision())
            .setCalculatedAt(DateTime.now());

        ctx.insertInto(TRANSACTION_ENERGY)
            .set(record)
            .onDuplicateKeyUpdate()
            .set(record)
            .execute();
    }

    private static List<TransactionDetails.MeterValues> getMeterValues(DSLContext ctx,
                                                                       TransactionRecord transaction,
                                                                       TransactionStartRecord next) {
        Condition energyMeasurand = CONNECTOR_METER_VALUE.MEASURAND.isNull()
            .or(CONNECTOR_METER_VALUE.MEASURAND.in("", Measurand.ENERGY_ACTIVE_IMPORT_REGISTER.value()));

        List<ConnectorMeterValueRecord> records = new ArrayList<>(ctx.selectFrom(CONNECTOR_METER_VALUE)
            .where(CONNECTOR_METER_VALUE.TRANSACTION_PK.eq(transaction.getTransactionPk()))
            .and(energyMeasurand)
            .fetch());

        // unassigned readings: only the ones taken while this transaction was running
        Condition window = CONNECTOR_METER_VALUE.VALUE_TIMESTAMP.ge(transaction.getStartTimestamp());
        if (next != null) {
            window = window.and(CONNECTOR_METER_VALUE.VALUE_TIMESTAMP.lt(next.getStartTimestamp()));
        }
        if (transaction.getStopEventActor() == TransactionStopEventActor.station) {
            window = window.and(CONNECTOR_METER_VALUE.VALUE_TIMESTAMP.le(transaction.getStopTimestamp()));
        } else if (transaction.getStopEventActor() == TransactionStopEventActor.manual) {
            // the stop timestamp is an estimate, but the connector is not ours anymore after the person stopped it
            window = window.and(CONNECTOR_METER_VALUE.VALUE_TIMESTAMP.le(transaction.getStopEventTimestamp()));
        }

        records.addAll(ctx.selectFrom(CONNECTOR_METER_VALUE)
            .where(CONNECTOR_METER_VALUE.EVSE_PK.eq(transaction.getEvsePk()))
            .and(CONNECTOR_METER_VALUE.TRANSACTION_PK.isNull())
            .and(window)
            .and(energyMeasurand)
            .fetch());

        return records.stream()
            .map(r -> TransactionDetails.MeterValues.builder()
                .valueTimestamp(r.getValueTimestamp())
                .value(r.getValue())
                .readingContext(r.getReadingContext())
                .format(r.getFormat())
                .measurand(r.getMeasurand())
                .location(r.getLocation())
                .unit(r.getUnit())
                .phase(r.getPhase())
                .build())
            .toList();
    }

    private static EnumSet<EnergyReviewReason> toReasons(String value) {
        var reasons = EnumSet.noneOf(EnergyReviewReason.class);
        if (value != null) {
            Splitter.on(',').omitEmptyStrings().split(value)
                .forEach(it -> reasons.add(EnergyReviewReason.valueOf(it)));
        }
        return reasons;
    }
}

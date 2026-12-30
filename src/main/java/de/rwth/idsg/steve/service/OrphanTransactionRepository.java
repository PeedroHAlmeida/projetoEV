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

import lombok.RequiredArgsConstructor;
import org.joda.time.DateTime;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static jooq.steve.db.Tables.CONNECTOR_METER_VALUE;
import static jooq.steve.db.Tables.EVSE;
import static jooq.steve.db.Tables.TRANSACTION_START;
import static jooq.steve.db.Tables.TRANSACTION_STOP;

/**
 * Parameterized jOOQ repository for B-05 orphan transaction detection and reconciliation.
 */
@Repository
@RequiredArgsConstructor
public class OrphanTransactionRepository {

    private static final Table<Record> AUDIT_TABLE = DSL.table(DSL.name("transaction_orphan_audit"));
    private static final Field<Integer> AUDIT_TX_PK = DSL.field(DSL.name("transaction_pk"), Integer.class);
    private static final Field<String> AUDIT_REASON = DSL.field(DSL.name("closure_reason"), String.class);
    private static final Field<Boolean> AUDIT_RECONCILED = DSL.field(DSL.name("reconciled_late_stop"), Boolean.class);
    private static final Field<DateTime> AUDIT_RECONCILED_AT = DSL.field(DSL.name("reconciled_at"), DateTime.class);

    private final DSLContext ctx;

    public List<OpenTransactionCandidate> findOpenTransactionsStartedBefore(Instant cutoff) {
        DateTime cutoffJoda = new DateTime(cutoff.toEpochMilli());
        return ctx.select(
                TRANSACTION_START.TRANSACTION_PK,
                EVSE.CHARGE_BOX_ID,
                TRANSACTION_START.START_VALUE,
                TRANSACTION_START.START_TIMESTAMP
            )
            .from(TRANSACTION_START)
            .join(EVSE).on(EVSE.EVSE_PK.eq(TRANSACTION_START.EVSE_PK))
            .where(TRANSACTION_START.START_TIMESTAMP.lessOrEqual(cutoffJoda))
            .andNotExists(
                ctx.selectOne()
                    .from(TRANSACTION_STOP)
                    .where(TRANSACTION_STOP.TRANSACTION_PK.eq(TRANSACTION_START.TRANSACTION_PK))
            )
            .fetch(r -> new OpenTransactionCandidate(
                r.get(TRANSACTION_START.TRANSACTION_PK),
                r.get(EVSE.CHARGE_BOX_ID),
                r.get(TRANSACTION_START.START_VALUE),
                r.get(TRANSACTION_START.START_TIMESTAMP) != null
                    ? Instant.ofEpochMilli(r.get(TRANSACTION_START.START_TIMESTAMP).getMillis())
                    : Instant.EPOCH
            ));
    }

    public Optional<LastMeterReading> findLatestEnergyReading(int transactionPk) {
        return ctx.select(CONNECTOR_METER_VALUE.VALUE, CONNECTOR_METER_VALUE.VALUE_TIMESTAMP)
            .from(CONNECTOR_METER_VALUE)
            .where(CONNECTOR_METER_VALUE.TRANSACTION_PK.eq(transactionPk))
            .and(CONNECTOR_METER_VALUE.VALUE.isNotNull())
            .orderBy(CONNECTOR_METER_VALUE.VALUE_TIMESTAMP.desc())
            .limit(1)
            .fetchOptional(r -> new LastMeterReading(
                r.get(CONNECTOR_METER_VALUE.VALUE),
                r.get(CONNECTOR_METER_VALUE.VALUE_TIMESTAMP) != null
                    ? Instant.ofEpochMilli(r.get(CONNECTOR_METER_VALUE.VALUE_TIMESTAMP).getMillis())
                    : null
            ));
    }

    @Transactional
    public boolean closeAsAutoOrphanIfStillOpen(
            int transactionPk,
            Instant stopTimestamp,
            String stopValue,
            String closureReason) {

        boolean alreadyStopped = ctx.fetchExists(
            ctx.selectOne()
                .from(TRANSACTION_STOP)
                .where(TRANSACTION_STOP.TRANSACTION_PK.eq(transactionPk))
        );
        if (alreadyStopped) {
            return false;
        }

        DateTime now = DateTime.now();
        DateTime stopTs = new DateTime(stopTimestamp.toEpochMilli());

        ctx.insertInto(
                TRANSACTION_STOP,
                TRANSACTION_STOP.TRANSACTION_PK,
                TRANSACTION_STOP.EVENT_TIMESTAMP,
                DSL.field(DSL.name("event_actor"), String.class),
                TRANSACTION_STOP.STOP_TIMESTAMP,
                TRANSACTION_STOP.STOP_VALUE,
                TRANSACTION_STOP.STOP_REASON
            )
            .values(transactionPk, now, "auto_orphan", stopTs, stopValue, closureReason)
            .execute();

        ctx.insertInto(AUDIT_TABLE, AUDIT_TX_PK, AUDIT_REASON, AUDIT_RECONCILED)
            .values(transactionPk, closureReason, false)
            .onDuplicateKeyIgnore()
            .execute();

        return true;
    }

    public boolean isAutoOrphanClosed(int transactionPk) {
        return ctx.fetchExists(
            ctx.selectOne()
                .from(AUDIT_TABLE)
                .where(AUDIT_TX_PK.eq(transactionPk))
        );
    }

    public void markLateStopReconciled(int transactionPk) {
        ctx.update(AUDIT_TABLE)
            .set(AUDIT_RECONCILED, true)
            .set(AUDIT_RECONCILED_AT, DateTime.now())
            .where(AUDIT_TX_PK.eq(transactionPk))
            .execute();
    }

    public record OpenTransactionCandidate(
        int transactionPk,
        String chargeBoxId,
        String startValue,
        Instant startTimestamp
    ) {
    }

    public record LastMeterReading(String value, Instant timestamp) {
    }
}

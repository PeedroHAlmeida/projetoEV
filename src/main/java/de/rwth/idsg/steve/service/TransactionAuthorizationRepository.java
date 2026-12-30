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
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Parameterized jOOQ repository for B-03 transaction_authorization satellite table.
 */
@Repository
@RequiredArgsConstructor
public class TransactionAuthorizationRepository {

    private static final Table<Record> TABLE = DSL.table(DSL.name("transaction_authorization"));
    private static final Field<Integer> TX_PK = DSL.field(DSL.name("transaction_pk"), Integer.class);
    private static final Field<String> AUTH_STATUS = DSL.field(DSL.name("authorization_status"), String.class);
    private static final Field<Boolean> VALIDATION_ERRORS = DSL.field(
        DSL.name("validation_has_errors"), Boolean.class
    );

    private final DSLContext ctx;

    public void upsert(int transactionPk, AuthorizationOutcome outcome, boolean validationHasErrors) {
        ctx.insertInto(TABLE, TX_PK, AUTH_STATUS, VALIDATION_ERRORS)
            .values(transactionPk, outcome.name(), validationHasErrors)
            .onDuplicateKeyUpdate()
            .set(AUTH_STATUS, outcome.name())
            .set(VALIDATION_ERRORS, validationHasErrors)
            .execute();
    }

    public Optional<AuthorizationOutcome> findOutcome(int transactionPk) {
        return ctx.select(AUTH_STATUS)
            .from(TABLE)
            .where(TX_PK.eq(transactionPk))
            .fetchOptional(AUTH_STATUS)
            .map(AuthorizationOutcome::valueOf);
    }
}

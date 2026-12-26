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
package de.rwth.idsg.steve.repository;

import de.rwth.idsg.steve.repository.dto.TransactionDetails;
import de.rwth.idsg.steve.repository.dto.TransactionEnergy;
import jooq.steve.db.tables.records.TransactionRecord;
import jooq.steve.db.tables.records.TransactionStartRecord;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public interface TransactionEnergyRepository {

    /**
     * Reads the data of a transaction and stores the result of the calculation atomically. Concurrent updates of the
     * same transaction are serialized. Does nothing, if the transaction does not exist or the result is empty.
     */
    void update(int transactionPk, Function<Snapshot, Optional<TransactionEnergy>> calculation);

    Optional<TransactionEnergy> find(int transactionPk);

    /**
     * @param meterValues energy readings assigned to the transaction, and unassigned readings of the same connector
     *                    which were taken while it was running
     */
    record Snapshot(TransactionRecord transaction,
                    @Nullable TransactionStartRecord nextTransactionStart,
                    List<TransactionDetails.MeterValues> meterValues,
                    @Nullable TransactionEnergy current) {
    }
}

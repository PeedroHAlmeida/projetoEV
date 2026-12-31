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
package de.rwth.idsg.steve.customer;

import de.rwth.idsg.steve.SteveException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/**
 * Prepaid customer wallet with immutable idempotent ledger entries (C-06).
 *
 * <p>All monetary amounts use {@link BigDecimal} with scale 2 (BRL, HALF_UP).
 * Duplicate operations with the same {@code idempotencyKey} are safely ignored.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WalletService {

    public static final String DEFAULT_CURRENCY = "BRL";

    private final DSLContext dsl;

    public record WalletSummary(long walletId, long customerId, BigDecimal balance, String currency) {
    }

    public record LedgerEntry(
        long entryId,
        String entryType,
        BigDecimal amount,
        String currency,
        String idempotencyKey,
        Integer referenceTransactionPk,
        String description,
        Instant createdAt
    ) {
    }

    @Transactional
    public WalletSummary getOrCreateWallet(long customerId) {
        Record rec = dsl.fetchOne(
            "SELECT wallet_id, customer_id, balance, currency FROM wallet WHERE customer_id = ?",
            customerId
        );
        if (rec == null) {
            // AF-014: INSERT IGNORE eliminates concurrent duplicate-key race on first wallet access.
            dsl.execute(
                "INSERT IGNORE INTO wallet (customer_id, currency, balance) VALUES (?, ?, 0.00)",
                customerId,
                DEFAULT_CURRENCY
            );
            rec = dsl.fetchOne(
                "SELECT wallet_id, customer_id, balance, currency FROM wallet WHERE customer_id = ?",
                customerId
            );
        }
        return toSummary(rec);
    }

    public BigDecimal getBalance(long customerId) {
        Record rec = dsl.fetchOne("SELECT balance FROM wallet WHERE customer_id = ?", customerId);
        if (rec == null || rec.get("balance", BigDecimal.class) == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return normalizeAmount(rec.get("balance", BigDecimal.class));
    }

    public boolean hasSufficientBalance(long customerId, BigDecimal minimumRequired) {
        BigDecimal min = normalizeAmount(minimumRequired == null ? BigDecimal.ZERO : minimumRequired);
        return getBalance(customerId).compareTo(min) >= 0;
    }

    @Transactional
    public WalletSummary credit(long customerId, BigDecimal amount, String idempotencyKey, String description) {
        BigDecimal normalized = requirePositiveAmount(amount);
        return applyLedgerEntry(customerId, "CREDIT", normalized, idempotencyKey, null, description);
    }

    @Transactional
    public WalletSummary refund(
            long customerId,
            BigDecimal amount,
            String idempotencyKey,
            Integer referenceTransactionPk,
            String description) {
        BigDecimal normalized = requirePositiveAmount(amount);
        return applyLedgerEntry(customerId, "REFUND", normalized, idempotencyKey, referenceTransactionPk, description);
    }

    @Transactional
    public WalletSummary debit(
            long customerId,
            BigDecimal amount,
            String idempotencyKey,
            Integer referenceTransactionPk,
            String description) {
        BigDecimal normalized = requirePositiveAmount(amount);
        return applyLedgerEntry(customerId, "DEBIT", normalized, idempotencyKey, referenceTransactionPk, description);
    }

    public List<LedgerEntry> listEntries(long customerId, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        return dsl.fetch(
            "SELECT wl.entry_id, wl.entry_type, wl.amount, wl.currency, wl.idempotency_key, "
                + "wl.reference_transaction_pk, wl.description, wl.created_at "
                + "FROM wallet_ledger wl "
                + "JOIN wallet w ON w.wallet_id = wl.wallet_id "
                + "WHERE w.customer_id = ? "
                + "ORDER BY wl.created_at DESC LIMIT ?",
            customerId,
            safeLimit
        ).map(WalletService::toLedgerEntry);
    }

    /**
     * Returns all wallet ledger entries for a customer within {@code [fromInclusive, toExclusive)} (AF-014).
     */
    public List<LedgerEntry> listEntriesInPeriod(long customerId, Instant fromInclusive, Instant toExclusive) {
        return dsl.fetch(
            "SELECT wl.entry_id, wl.entry_type, wl.amount, wl.currency, wl.idempotency_key, "
                + "wl.reference_transaction_pk, wl.description, wl.created_at "
                + "FROM wallet_ledger wl "
                + "JOIN wallet w ON w.wallet_id = wl.wallet_id "
                + "WHERE w.customer_id = ? AND wl.created_at >= ? AND wl.created_at < ? "
                + "ORDER BY wl.created_at DESC",
            customerId,
            Timestamp.from(fromInclusive),
            Timestamp.from(toExclusive)
        ).map(WalletService::toLedgerEntry);
    }

    /**
     * Returns complete wallet ledger history without arbitrary 200-row truncation for LGPD export (AF-014).
     */
    public List<LedgerEntry> listAllEntries(long customerId) {
        return dsl.fetch(
            "SELECT wl.entry_id, wl.entry_type, wl.amount, wl.currency, wl.idempotency_key, "
                + "wl.reference_transaction_pk, wl.description, wl.created_at "
                + "FROM wallet_ledger wl "
                + "JOIN wallet w ON w.wallet_id = wl.wallet_id "
                + "WHERE w.customer_id = ? "
                + "ORDER BY wl.created_at DESC",
            customerId
        ).map(WalletService::toLedgerEntry);
    }

    private WalletSummary applyLedgerEntry(
            long customerId,
            String entryType,
            BigDecimal amount,
            String idempotencyKey,
            Integer referenceTransactionPk,
            String description) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new SteveException.BadRequest("Chave de idempotência obrigatória.");
        }
        String trimmedKey = idempotencyKey.trim();
        WalletSummary wallet = getOrCreateWallet(customerId);

        // AF-014: Acquire row-level lock BEFORE checking idempotency key to prevent concurrent race.
        Record locked = dsl.fetchOne(
            "SELECT wallet_id, customer_id, balance, currency FROM wallet WHERE wallet_id = ? FOR UPDATE",
            wallet.walletId()
        );
        BigDecimal currentBalance = normalizeAmount(locked.get("balance", BigDecimal.class));

        Record existing = dsl.fetchOne(
            "SELECT entry_id FROM wallet_ledger WHERE idempotency_key = ?",
            trimmedKey
        );
        if (existing != null) {
            log.info("Idempotent wallet {} skipped for customerId={} key={}", entryType, customerId, trimmedKey);
            return new WalletSummary(wallet.walletId(), customerId, currentBalance, DEFAULT_CURRENCY);
        }

        BigDecimal delta = "DEBIT".equals(entryType) ? amount.negate() : amount;
        BigDecimal newBalance = currentBalance.add(delta).setScale(2, RoundingMode.HALF_UP);

        try {
            dsl.execute(
                "INSERT INTO wallet_ledger (wallet_id, entry_type, amount, currency, idempotency_key, "
                    + "reference_transaction_pk, description) VALUES (?, ?, ?, ?, ?, ?, ?)",
                wallet.walletId(),
                entryType,
                amount,
                DEFAULT_CURRENCY,
                trimmedKey,
                referenceTransactionPk,
                description == null ? entryType : description
            );
        } catch (DataIntegrityViolationException dup) {
            log.info("Concurrent idempotent wallet {} skipped for customerId={} key={}", entryType, customerId, trimmedKey);
            return new WalletSummary(wallet.walletId(), customerId, currentBalance, DEFAULT_CURRENCY);
        }
        dsl.execute(
            "UPDATE wallet SET balance = ? WHERE wallet_id = ?",
            newBalance,
            wallet.walletId()
        );

        log.info("Applied wallet {} amount={} BRL customerId={} txPk={}",
            entryType, amount, customerId, referenceTransactionPk);
        return new WalletSummary(wallet.walletId(), customerId, newBalance, DEFAULT_CURRENCY);
    }

    private static LedgerEntry toLedgerEntry(Record rec) {
        Timestamp ts = rec.get("created_at", Timestamp.class);
        return new LedgerEntry(
            rec.get("entry_id", Long.class),
            rec.get("entry_type", String.class),
            normalizeAmount(rec.get("amount", BigDecimal.class)),
            rec.get("currency", String.class),
            rec.get("idempotency_key", String.class),
            rec.get("reference_transaction_pk", Integer.class),
            rec.get("description", String.class),
            ts == null ? Instant.EPOCH : ts.toInstant()
        );
    }

    public static BigDecimal normalizeAmount(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal requirePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SteveException.BadRequest("O valor deve ser maior que zero.");
        }
        return normalizeAmount(amount);
    }

    private static WalletSummary toSummary(Record rec) {
        return new WalletSummary(
            rec.get("wallet_id", Long.class),
            rec.get("customer_id", Long.class),
            normalizeAmount(rec.get("balance", BigDecimal.class)),
            rec.get("currency", String.class)
        );
    }
}

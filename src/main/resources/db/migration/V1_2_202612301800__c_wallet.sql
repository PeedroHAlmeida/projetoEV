-- C-06: Prepaid customer wallet and immutable ledger entries.

CREATE TABLE IF NOT EXISTS wallet (
    wallet_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    customer_id BIGINT UNSIGNED NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'BRL',
    balance DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (wallet_id),
    UNIQUE KEY UQ_wallet_customer (customer_id),
    CONSTRAINT FK_wallet_customer FOREIGN KEY (customer_id) REFERENCES customer_account (customer_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS wallet_ledger (
    entry_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    wallet_id BIGINT UNSIGNED NOT NULL,
    entry_type ENUM('CREDIT', 'DEBIT', 'REFUND') NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'BRL',
    idempotency_key VARCHAR(128) NOT NULL,
    reference_transaction_pk INT UNSIGNED NULL,
    description VARCHAR(255) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (entry_id),
    UNIQUE KEY UQ_wallet_idempotency (idempotency_key),
    KEY IDX_wallet_ledger_wallet (wallet_id, created_at),
    CONSTRAINT FK_ledger_wallet FOREIGN KEY (wallet_id) REFERENCES wallet (wallet_id) ON DELETE CASCADE,
    CONSTRAINT FK_ledger_transaction FOREIGN KEY (reference_transaction_pk) REFERENCES transaction_start (transaction_pk) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

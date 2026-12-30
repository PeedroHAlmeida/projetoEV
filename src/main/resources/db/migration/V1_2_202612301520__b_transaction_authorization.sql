-- B-03: Persist authorization outcome of every OCPP StartTransaction.
-- Satellite table keeps core transaction_start untouched and preserves backward compatibility.
CREATE TABLE IF NOT EXISTS transaction_authorization (
    transaction_pk int unsigned NOT NULL,
    authorization_status varchar(32) NOT NULL,
    validation_has_errors tinyint(1) NOT NULL DEFAULT 0,
    recorded_at timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (transaction_pk),
    KEY IDX_tx_auth_status (authorization_status),
    CONSTRAINT FK_tx_auth_transaction_pk FOREIGN KEY (transaction_pk)
        REFERENCES transaction_start (transaction_pk) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

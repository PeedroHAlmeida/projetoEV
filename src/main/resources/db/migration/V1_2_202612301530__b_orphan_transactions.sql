-- B-05: Support automatic orphan transaction closure and late-stop reconciliation.
ALTER TABLE transaction_stop
    MODIFY COLUMN event_actor ENUM('station', 'manual', 'auto_orphan') DEFAULT NULL;

CREATE TABLE IF NOT EXISTS transaction_orphan_audit (
    transaction_pk int unsigned NOT NULL,
    closure_reason varchar(64) NOT NULL,
    closed_at timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    reconciled_late_stop tinyint(1) NOT NULL DEFAULT 0,
    reconciled_at timestamp(6) NULL DEFAULT NULL,
    PRIMARY KEY (transaction_pk),
    CONSTRAINT FK_orphan_audit_tx_pk FOREIGN KEY (transaction_pk)
        REFERENCES transaction_start (transaction_pk) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

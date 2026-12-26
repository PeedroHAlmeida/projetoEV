-- B-02: energy delivered per transaction, calculated by the CSMS. The raw readings stay untouched in
-- transaction_start, transaction_stop and connector_meter_value.
CREATE TABLE transaction_energy (
    transaction_pk int(10) unsigned NOT NULL,
    energy_wh bigint NULL,
    source varchar(32) NOT NULL,
    needs_review tinyint(1) NOT NULL DEFAULT 0,
    review_reasons varchar(255) NULL,
    revision int NOT NULL,
    calculated_at timestamp(6) NOT NULL DEFAULT current_timestamp(6),
    PRIMARY KEY (transaction_pk),
    CONSTRAINT FK_transaction_energy_transaction_pk FOREIGN KEY (transaction_pk)
        REFERENCES transaction_start (transaction_pk) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB;

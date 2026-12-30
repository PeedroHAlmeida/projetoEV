-- C-05: Commercial tariff engine and immutable per-session charging records.
-- Core OCPP transaction tables are intentionally NOT altered.

CREATE TABLE IF NOT EXISTS tariff (
    tariff_id bigint unsigned NOT NULL AUTO_INCREMENT,
    tenant_id bigint unsigned NOT NULL DEFAULT 1,
    name varchar(255) NOT NULL,
    currency char(3) NOT NULL DEFAULT 'BRL',
    price_per_kwh decimal(10,4) NOT NULL DEFAULT 0.0000,
    price_per_minute decimal(10,4) NOT NULL DEFAULT 0.0000,
    session_fee decimal(10,2) NOT NULL DEFAULT 0.00,
    idle_fee_per_minute decimal(10,4) NOT NULL DEFAULT 0.0000,
    location_id bigint unsigned DEFAULT NULL,
    charge_box_id varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci DEFAULT NULL,
    connector_id int DEFAULT NULL,
    active tinyint(1) NOT NULL DEFAULT 1,
    created_at timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (tariff_id),
    KEY IDX_tariff_location (location_id),
    KEY IDX_tariff_charge_box (charge_box_id),
    CONSTRAINT FK_tariff_location FOREIGN KEY (location_id)
        REFERENCES location (location_id) ON DELETE CASCADE ON UPDATE NO ACTION,
    CONSTRAINT FK_tariff_charge_box FOREIGN KEY (charge_box_id)
        REFERENCES charge_box (charge_box_id) ON DELETE CASCADE ON UPDATE NO ACTION,
    CONSTRAINT CHK_tariff_non_negative CHECK (
        price_per_kwh >= 0 AND price_per_minute >= 0 AND session_fee >= 0 AND idle_fee_per_minute >= 0
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS charging_session_charge (
    charge_id bigint unsigned NOT NULL AUTO_INCREMENT,
    tenant_id bigint unsigned NOT NULL DEFAULT 1,
    transaction_pk int unsigned NOT NULL,
    revision int NOT NULL DEFAULT 1,
    tariff_id bigint unsigned DEFAULT NULL,
    tariff_snapshot_json json NOT NULL,
    energy_wh bigint DEFAULT NULL,
    duration_seconds int NOT NULL DEFAULT 0,
    total_amount decimal(12,2) DEFAULT NULL,
    currency char(3) NOT NULL DEFAULT 'BRL',
    status enum('CALCULATED','NEEDS_REVIEW','WAIVED','SUPERSEDED') NOT NULL,
    calculated_at timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (charge_id),
    UNIQUE KEY UQ_charge_tx_revision (transaction_pk, revision),
    KEY IDX_charge_status (status),
    CONSTRAINT FK_charge_transaction FOREIGN KEY (transaction_pk)
        REFERENCES transaction_start (transaction_pk) ON DELETE CASCADE ON UPDATE NO ACTION,
    CONSTRAINT FK_charge_tariff FOREIGN KEY (tariff_id)
        REFERENCES tariff (tariff_id) ON DELETE SET NULL ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

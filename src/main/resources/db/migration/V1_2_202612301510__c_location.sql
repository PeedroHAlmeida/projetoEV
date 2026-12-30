-- C-04: Commercial base model — Operator, Location (Site) and ChargeBox-to-Location assignment.
-- Core table `charge_box` is intentionally NOT modified (satellite table pattern).

CREATE TABLE IF NOT EXISTS operator (
    operator_id bigint unsigned NOT NULL AUTO_INCREMENT,
    tenant_id bigint unsigned NOT NULL DEFAULT 1,
    legal_name varchar(255) NOT NULL,
    trade_name varchar(255) NOT NULL,
    tax_id varchar(32) NOT NULL,
    active tinyint(1) NOT NULL DEFAULT 1,
    created_at timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (operator_id),
    UNIQUE KEY UQ_operator_tenant_tax_id (tenant_id, tax_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS location (
    location_id bigint unsigned NOT NULL AUTO_INCREMENT,
    tenant_id bigint unsigned NOT NULL DEFAULT 1,
    operator_id bigint unsigned NOT NULL,
    name varchar(255) NOT NULL,
    address_pk int DEFAULT NULL,
    latitude decimal(11,8) NOT NULL,
    longitude decimal(11,8) NOT NULL,
    opening_hours varchar(255) DEFAULT '24/7',
    access_type enum('PUBLIC','PRIVATE') NOT NULL DEFAULT 'PUBLIC',
    max_power_kw decimal(10,2) DEFAULT NULL,
    active tinyint(1) NOT NULL DEFAULT 1,
    created_at timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (location_id),
    KEY IDX_location_operator (operator_id),
    CONSTRAINT FK_location_operator FOREIGN KEY (operator_id)
        REFERENCES operator (operator_id) ON DELETE RESTRICT ON UPDATE NO ACTION,
    CONSTRAINT FK_location_address FOREIGN KEY (address_pk)
        REFERENCES address (address_pk) ON DELETE SET NULL ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS charge_box_location (
    charge_box_id varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
    location_id bigint unsigned NOT NULL,
    tenant_id bigint unsigned NOT NULL DEFAULT 1,
    assigned_at timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (charge_box_id),
    KEY IDX_cbl_location (location_id),
    CONSTRAINT FK_cbl_charge_box FOREIGN KEY (charge_box_id)
        REFERENCES charge_box (charge_box_id) ON DELETE CASCADE ON UPDATE NO ACTION,
    CONSTRAINT FK_cbl_location FOREIGN KEY (location_id)
        REFERENCES location (location_id) ON DELETE RESTRICT ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Etapa 2.3: Firmware Campaigns (B-13), DataTransfer Log (B-15), and OCPP Retention Policy (B-18)

CREATE TABLE IF NOT EXISTS firmware_campaign (
    campaign_id VARCHAR(64) NOT NULL,
    tenant_id BIGINT UNSIGNED NOT NULL DEFAULT 1,
    name VARCHAR(150) NOT NULL,
    firmware_url VARCHAR(512) NOT NULL,
    max_parallelism INT NOT NULL DEFAULT 5,
    window_start_hour TINYINT NOT NULL DEFAULT 0,
    window_end_hour TINYINT NOT NULL DEFAULT 23,
    status VARCHAR(24) NOT NULL DEFAULT 'CREATED',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (campaign_id),
    KEY idx_fw_campaign_tenant (tenant_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ocpp_data_transfer_log (
    transfer_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    charge_box_id VARCHAR(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
    vendor_id VARCHAR(255) NOT NULL,
    message_id VARCHAR(128) NULL,
    data_payload TEXT NULL,
    response_status VARCHAR(32) NOT NULL,
    received_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (transfer_id),
    KEY idx_dt_vendor_received (vendor_id, received_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ocpp_retention_policy (
    category VARCHAR(64) NOT NULL,
    retention_days INT NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO ocpp_retention_policy (category, retention_days) VALUES
    ('METER_VALUES', 365),
    ('CONNECTOR_STATUS', 180),
    ('SECURITY_EVENTS', 365),
    ('FINANCIAL_TRANSACTIONS', 1825);

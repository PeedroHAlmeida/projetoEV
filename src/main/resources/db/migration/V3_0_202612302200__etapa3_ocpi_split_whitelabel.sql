-- Etapa 3.2 & 3.3: OCPI 2.2.1 Partners (C-19), Payment Split Rules (C-22), and Tenant White-label (D-23)

CREATE TABLE IF NOT EXISTS ocpi_partner (
    partner_id VARCHAR(64) NOT NULL,
    tenant_id BIGINT UNSIGNED NOT NULL DEFAULT 1,
    country_code CHAR(2) NOT NULL,
    party_id VARCHAR(3) NOT NULL,
    role VARCHAR(16) NOT NULL DEFAULT 'EMSP',
    token_hash CHAR(64) NOT NULL,
    versions_url VARCHAR(512) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (partner_id),
    UNIQUE KEY uk_ocpi_party (tenant_id, country_code, party_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS partner_split_rule (
    rule_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT UNSIGNED NOT NULL DEFAULT 1,
    location_id BIGINT UNSIGNED NOT NULL,
    operator_percent DECIMAL(5,2) NOT NULL,
    site_owner_percent DECIMAL(5,2) NOT NULL,
    reseller_percent DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (rule_id),
    KEY idx_split_location (tenant_id, location_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tenant_whitelabel (
    tenant_id BIGINT UNSIGNED NOT NULL,
    brand_name VARCHAR(120) NOT NULL,
    custom_domain VARCHAR(255) NULL,
    logo_url VARCHAR(512) NULL,
    primary_color VARCHAR(16) NOT NULL DEFAULT '#10b981',
    accent_color VARCHAR(16) NOT NULL DEFAULT '#0f172a',
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

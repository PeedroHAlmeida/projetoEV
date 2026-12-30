-- Etapa 2.2: Fiscal NFS-e/NF-e (C-12), Corporate B2B Fleets (C-14), Refunds/Disputes (C-15), Subscriptions (C-17)

CREATE TABLE IF NOT EXISTS fiscal_invoice (
    invoice_id VARCHAR(64) NOT NULL,
    tenant_id BIGINT UNSIGNED NOT NULL DEFAULT 1,
    payment_id VARCHAR(64) NOT NULL,
    customer_id BIGINT UNSIGNED NOT NULL,
    invoice_type VARCHAR(16) NOT NULL DEFAULT 'NFSE',
    municipality_code VARCHAR(16) NOT NULL,
    invoice_number VARCHAR(64) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ISSUED',
    amount DECIMAL(12,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'BRL',
    issued_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    cancelled_at TIMESTAMP(6) NULL,
    PRIMARY KEY (invoice_id),
    UNIQUE KEY uk_fiscal_payment (payment_id),
    KEY idx_fiscal_tenant_issued (tenant_id, issued_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS fleet_company (
    fleet_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT UNSIGNED NOT NULL DEFAULT 1,
    company_name VARCHAR(180) NOT NULL,
    cnpj VARCHAR(18) NOT NULL,
    parent_id_tag VARCHAR(64) NOT NULL,
    monthly_limit_brl DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (fleet_id),
    UNIQUE KEY uk_fleet_cnpj (tenant_id, cnpj)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS fleet_member (
    member_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    fleet_id BIGINT UNSIGNED NOT NULL,
    customer_id BIGINT UNSIGNED NOT NULL,
    cost_center VARCHAR(64) NOT NULL,
    monthly_cap_brl DECIMAL(12,2) NULL,
    PRIMARY KEY (member_id),
    UNIQUE KEY uk_fleet_member (fleet_id, customer_id),
    CONSTRAINT fk_fleet_member_company FOREIGN KEY (fleet_id) REFERENCES fleet_company (fleet_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS refund_dispute (
    refund_id VARCHAR(64) NOT NULL,
    tenant_id BIGINT UNSIGNED NOT NULL DEFAULT 1,
    payment_id VARCHAR(64) NOT NULL,
    customer_id BIGINT UNSIGNED NOT NULL,
    transaction_pk INT UNSIGNED NULL,
    amount DECIMAL(12,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'BRL',
    reason VARCHAR(255) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING_APPROVAL',
    approved_by VARCHAR(120) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    resolved_at TIMESTAMP(6) NULL,
    PRIMARY KEY (refund_id),
    KEY idx_refund_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS subscription_plan (
    plan_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT UNSIGNED NOT NULL DEFAULT 1,
    plan_scope VARCHAR(24) NOT NULL,
    name VARCHAR(120) NOT NULL,
    monthly_price_brl DECIMAL(12,2) NOT NULL,
    included_kwh DECIMAL(10,3) NOT NULL DEFAULT 0.000,
    discount_percent DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (plan_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS customer_subscription (
    subscription_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    plan_id BIGINT UNSIGNED NOT NULL,
    customer_id BIGINT UNSIGNED NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    current_period_end TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (subscription_id),
    KEY idx_sub_customer (customer_id, status),
    CONSTRAINT fk_sub_plan FOREIGN KEY (plan_id) REFERENCES subscription_plan (plan_id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Etapa 2.1: Multi-tenancy (C-09, B-19), Immutable Audit Trail (C-10), and Operator 2FA TOTP (C-11)

CREATE TABLE IF NOT EXISTS tenant (
    tenant_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    slug VARCHAR(64) NOT NULL,
    name VARCHAR(150) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    sso_issuer_url VARCHAR(255) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (tenant_id),
    UNIQUE KEY uk_tenant_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO tenant (tenant_id, slug, name, active)
VALUES (1, 'default', 'Projeto EV (Default)', TRUE);

CREATE TABLE IF NOT EXISTS charge_box_tenant (
    charge_box_id VARCHAR(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
    tenant_id BIGINT UNSIGNED NOT NULL DEFAULT 1,
    assigned_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (charge_box_id),
    KEY idx_charge_box_tenant (tenant_id),
    CONSTRAINT fk_cbt_charge_box FOREIGN KEY (charge_box_id) REFERENCES charge_box (charge_box_id) ON DELETE CASCADE,
    CONSTRAINT fk_cbt_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (tenant_id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS audit_log (
    audit_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT UNSIGNED NOT NULL DEFAULT 1,
    actor VARCHAR(120) NOT NULL,
    actor_roles VARCHAR(255) NOT NULL,
    http_method VARCHAR(16) NOT NULL,
    resource_path VARCHAR(255) NOT NULL,
    action VARCHAR(120) NOT NULL,
    remote_ip VARCHAR(64) NULL,
    before_json TEXT NULL,
    after_json TEXT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (audit_id),
    KEY idx_audit_tenant_created (tenant_id, created_at),
    KEY idx_audit_actor_created (actor, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS web_user_totp (
    username VARCHAR(120) NOT NULL,
    secret_base32 VARCHAR(128) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    enrolled_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

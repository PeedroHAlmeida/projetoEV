-- C-07: Payment gateway transactions & webhook idempotency log
-- C-08: LGPD consent records & data subject privacy requests

CREATE TABLE IF NOT EXISTS payment_transaction (
    payment_id VARCHAR(64) NOT NULL,
    customer_id BIGINT UNSIGNED NOT NULL,
    gateway VARCHAR(32) NOT NULL,
    method VARCHAR(16) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'BRL',
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    external_id VARCHAR(128) NULL,
    pix_qr_code TEXT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    confirmed_at TIMESTAMP(6) NULL,
    PRIMARY KEY (payment_id),
    KEY idx_payment_customer_created (customer_id, created_at),
    KEY idx_payment_status_created (status, created_at),
    CONSTRAINT fk_payment_customer FOREIGN KEY (customer_id) REFERENCES customer_account (customer_id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS payment_webhook_event (
    event_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    gateway VARCHAR(32) NOT NULL,
    provider_event_id VARCHAR(128) NOT NULL,
    payment_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    signature_valid BOOLEAN NOT NULL,
    processed_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (event_id),
    UNIQUE KEY uk_webhook_provider_event (gateway, provider_event_id),
    KEY idx_webhook_payment (payment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS customer_consent (
    consent_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    customer_id BIGINT UNSIGNED NOT NULL,
    terms_version VARCHAR(32) NOT NULL,
    legal_basis VARCHAR(64) NOT NULL,
    accepted_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    revoked_at TIMESTAMP(6) NULL,
    PRIMARY KEY (consent_id),
    KEY idx_consent_customer (customer_id, accepted_at),
    CONSTRAINT fk_consent_customer FOREIGN KEY (customer_id) REFERENCES customer_account (customer_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS privacy_request (
    request_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    customer_id BIGINT UNSIGNED NOT NULL,
    request_type VARCHAR(16) NOT NULL,
    status VARCHAR(24) NOT NULL,
    requested_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    completed_at TIMESTAMP(6) NULL,
    PRIMARY KEY (request_id),
    KEY idx_privacy_customer (customer_id, requested_at),
    CONSTRAINT fk_privacy_customer FOREIGN KEY (customer_id) REFERENCES customer_account (customer_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Etapa 2.4: Outbound Webhooks (D-15) and Multichannel Notification Preferences (D-16)

CREATE TABLE IF NOT EXISTS webhook_subscription (
    subscription_id VARCHAR(64) NOT NULL,
    tenant_id BIGINT UNSIGNED NOT NULL DEFAULT 1,
    target_url VARCHAR(512) NOT NULL,
    secret VARCHAR(128) NOT NULL,
    event_types VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (subscription_id),
    KEY idx_webhook_sub_tenant (tenant_id, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS webhook_delivery_log (
    delivery_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    subscription_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    attempt INT NOT NULL DEFAULT 1,
    http_status INT NULL,
    success BOOLEAN NOT NULL DEFAULT FALSE,
    delivered_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (delivery_id),
    KEY idx_webhook_delivery_sub (subscription_id, delivered_at),
    CONSTRAINT fk_webhook_delivery_sub FOREIGN KEY (subscription_id) REFERENCES webhook_subscription (subscription_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notification_preference (
    preference_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    customer_id BIGINT UNSIGNED NOT NULL,
    channel VARCHAR(24) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (preference_id),
    UNIQUE KEY uk_notif_pref (customer_id, channel)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

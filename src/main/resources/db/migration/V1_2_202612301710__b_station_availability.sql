-- B-07: Station offline intervals for availability tracking and SLA/uptime calculation.
CREATE TABLE IF NOT EXISTS station_offline_period (
    period_id bigint unsigned NOT NULL AUTO_INCREMENT,
    charge_box_id varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
    offline_since timestamp(6) NOT NULL,
    online_at timestamp(6) NULL DEFAULT NULL,
    reason varchar(64) NOT NULL,
    PRIMARY KEY (period_id),
    KEY IDX_offline_cbid_since (charge_box_id, offline_since),
    CONSTRAINT FK_offline_charge_box FOREIGN KEY (charge_box_id)
        REFERENCES charge_box (charge_box_id) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

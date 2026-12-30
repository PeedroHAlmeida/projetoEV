-- ============================================================================
-- 02_schema_and_relationships.sql
-- Projeto EV — Schema consolidado MySQL 8.4 (InnoDB, UTF-8, UTC)
-- Contém:
--   PARTE A: Tabelas core do CSMS OCPP (SteVe 3.15.0 + transaction_energy B-02)
--   PARTE B: Views operacionais do CSMS
--   PARTE C: Tabelas satélites comerciais do Projeto EV (Operador, Locais,
--            Tarifas, Cobrança por Sessão, Conta de Motorista e Carteira)
-- ============================================================================

USE `projetoev`;

SET NAMES utf8mb4;
SET time_zone = '+00:00';
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================================
-- PARTE A — NÚCLEO OCPP / CSMS
-- ============================================================================

CREATE TABLE IF NOT EXISTS `address` (
  `address_pk` int NOT NULL AUTO_INCREMENT,
  `street` varchar(1000) DEFAULT NULL,
  `house_number` varchar(255) DEFAULT NULL,
  `zip_code` varchar(255) DEFAULT NULL,
  `city` varchar(255) DEFAULT NULL,
  `country` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`address_pk`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `charge_box` (
  `charge_box_pk` int NOT NULL AUTO_INCREMENT,
  `charge_box_id` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `endpoint_address` varchar(255) DEFAULT NULL,
  `ocpp_protocol` varchar(255) DEFAULT NULL,
  `registration_status` varchar(255) NOT NULL DEFAULT 'Accepted',
  `charge_point_vendor` varchar(255) DEFAULT NULL,
  `charge_point_model` varchar(255) DEFAULT NULL,
  `charge_point_serial_number` varchar(255) DEFAULT NULL,
  `charge_box_serial_number` varchar(255) DEFAULT NULL,
  `fw_version` varchar(255) DEFAULT NULL,
  `fw_update_status` varchar(255) DEFAULT NULL,
  `fw_update_timestamp` timestamp(6) NULL DEFAULT NULL,
  `iccid` varchar(255) DEFAULT NULL,
  `imsi` varchar(255) DEFAULT NULL,
  `meter_type` varchar(255) DEFAULT NULL,
  `meter_serial_number` varchar(255) DEFAULT NULL,
  `diagnostics_status` varchar(255) DEFAULT NULL,
  `diagnostics_timestamp` timestamp(6) NULL DEFAULT NULL,
  `last_heartbeat_timestamp` timestamp(6) NULL DEFAULT NULL,
  `description` mediumtext DEFAULT NULL,
  `note` mediumtext DEFAULT NULL,
  `location_latitude` decimal(11,8) DEFAULT NULL,
  `location_longitude` decimal(11,8) DEFAULT NULL,
  `address_pk` int DEFAULT NULL,
  `admin_address` varchar(255) DEFAULT NULL,
  `insert_connector_status_after_transaction_msg` tinyint(1) DEFAULT 1,
  `security_profile` int DEFAULT 0,
  `auth_password` varchar(255) DEFAULT NULL,
  `cpo_name` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`charge_box_pk`),
  UNIQUE KEY `chargeBoxId_UNIQUE` (`charge_box_id`),
  KEY `chargebox_op_ep_idx` (`ocpp_protocol`, `endpoint_address`),
  KEY `FK_charge_box_address_apk` (`address_pk`),
  CONSTRAINT `FK_charge_box_address_apk` FOREIGN KEY (`address_pk`)
    REFERENCES `address` (`address_pk`) ON DELETE SET NULL ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `connector` (
  `connector_pk` int unsigned NOT NULL AUTO_INCREMENT,
  `charge_box_id` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `connector_id` int NOT NULL,
  PRIMARY KEY (`connector_pk`),
  UNIQUE KEY `connector_cbid_cid_UNIQUE` (`charge_box_id`, `connector_id`),
  CONSTRAINT `FK_connector_charge_box_cbid` FOREIGN KEY (`charge_box_id`)
    REFERENCES `charge_box` (`charge_box_id`) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `connector_status` (
  `evse_pk` int unsigned NOT NULL,
  `status_timestamp` timestamp(6) NULL DEFAULT NULL,
  `status` varchar(255) DEFAULT NULL,
  `error_code` varchar(255) DEFAULT NULL,
  `error_info` varchar(255) DEFAULT NULL,
  `vendor_id` varchar(255) DEFAULT NULL,
  `vendor_error_code` varchar(255) DEFAULT NULL,
  KEY `FK_cs_pk_idx` (`evse_pk`),
  KEY `connector_status_cpk_st_idx` (`evse_pk`, `status_timestamp`),
  CONSTRAINT `FK_cs_pk` FOREIGN KEY (`evse_pk`)
    REFERENCES `connector` (`connector_pk`) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `ocpp_tag` (
  `ocpp_tag_pk` int NOT NULL AUTO_INCREMENT,
  `id_tag` varchar(255) NOT NULL,
  `parent_id_tag` varchar(255) DEFAULT NULL,
  `expiry_date` timestamp(6) NULL DEFAULT NULL,
  `max_active_transaction_count` int NOT NULL DEFAULT 1,
  `note` mediumtext DEFAULT NULL,
  PRIMARY KEY (`ocpp_tag_pk`),
  UNIQUE KEY `idTag_UNIQUE` (`id_tag`),
  KEY `user_expiryDate_idx` (`expiry_date`),
  KEY `FK_ocpp_tag_parent_id_tag` (`parent_id_tag`),
  CONSTRAINT `FK_ocpp_tag_parent_id_tag` FOREIGN KEY (`parent_id_tag`)
    REFERENCES `ocpp_tag` (`id_tag`) ON DELETE NO ACTION ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `user` (
  `user_pk` int NOT NULL AUTO_INCREMENT,
  `address_pk` int DEFAULT NULL,
  `first_name` varchar(255) DEFAULT NULL,
  `last_name` varchar(255) DEFAULT NULL,
  `birth_day` date DEFAULT NULL,
  `sex` char(1) DEFAULT NULL,
  `phone` varchar(255) DEFAULT NULL,
  `e_mail` varchar(255) DEFAULT NULL,
  `note` text DEFAULT NULL,
  PRIMARY KEY (`user_pk`),
  KEY `FK_user_address_apk` (`address_pk`),
  CONSTRAINT `FK_user_address_apk` FOREIGN KEY (`address_pk`)
    REFERENCES `address` (`address_pk`) ON DELETE SET NULL ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `user_ocpp_tag` (
  `user_pk` int NOT NULL,
  `ocpp_tag_pk` int NOT NULL,
  PRIMARY KEY (`user_pk`, `ocpp_tag_pk`),
  UNIQUE KEY `UQ_user_ocpp_tag_pk` (`ocpp_tag_pk`),
  CONSTRAINT `FK_uot_user_pk` FOREIGN KEY (`user_pk`)
    REFERENCES `user` (`user_pk`) ON DELETE CASCADE,
  CONSTRAINT `FK_uot_ocpp_tag_pk` FOREIGN KEY (`ocpp_tag_pk`)
    REFERENCES `ocpp_tag` (`ocpp_tag_pk`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `transaction_start` (
  `transaction_pk` int unsigned NOT NULL AUTO_INCREMENT,
  `event_timestamp` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `evse_pk` int unsigned NOT NULL,
  `id_tag` varchar(255) NOT NULL,
  `start_timestamp` timestamp(6) NULL DEFAULT NULL,
  `start_value` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`transaction_pk`),
  KEY `idTag_idx` (`id_tag`),
  KEY `evse_pk_idx` (`evse_pk`),
  KEY `transaction_start_idx` (`start_timestamp`),
  CONSTRAINT `FK_connector_pk_t` FOREIGN KEY (`evse_pk`)
    REFERENCES `connector` (`connector_pk`) ON DELETE CASCADE ON UPDATE NO ACTION,
  CONSTRAINT `FK_transaction_ocpp_tag_id_tag` FOREIGN KEY (`id_tag`)
    REFERENCES `ocpp_tag` (`id_tag`) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `transaction_stop` (
  `transaction_pk` int unsigned NOT NULL,
  `event_timestamp` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `event_actor` enum('station','manual') DEFAULT NULL,
  `stop_timestamp` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `stop_value` varchar(255) NOT NULL,
  `stop_reason` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`transaction_pk`, `event_timestamp`),
  CONSTRAINT `FK_transaction_stop_transaction_pk` FOREIGN KEY (`transaction_pk`)
    REFERENCES `transaction_start` (`transaction_pk`) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `transaction_stop_failed` (
  `transaction_pk` int DEFAULT NULL,
  `charge_box_id` varchar(255) DEFAULT NULL,
  `event_timestamp` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `event_actor` enum('station','manual') DEFAULT NULL,
  `stop_timestamp` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `stop_value` varchar(255) DEFAULT NULL,
  `stop_reason` varchar(255) DEFAULT NULL,
  `fail_reason` text DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `connector_meter_value` (
  `evse_pk` int unsigned NOT NULL,
  `transaction_pk` int unsigned DEFAULT NULL,
  `value_timestamp` timestamp(6) NULL DEFAULT NULL,
  `value` text DEFAULT NULL,
  `reading_context` varchar(255) DEFAULT NULL,
  `format` varchar(255) DEFAULT NULL,
  `measurand` varchar(255) DEFAULT NULL,
  `location` varchar(255) DEFAULT NULL,
  `unit` varchar(255) DEFAULT NULL,
  `phase` varchar(255) DEFAULT NULL,
  KEY `FK_cm_pk_idx` (`evse_pk`),
  KEY `FK_tid_cm_idx` (`transaction_pk`),
  KEY `cmv_value_timestamp_idx` (`value_timestamp`),
  CONSTRAINT `FK_pk_cm` FOREIGN KEY (`evse_pk`)
    REFERENCES `connector` (`connector_pk`) ON DELETE CASCADE ON UPDATE NO ACTION,
  CONSTRAINT `FK_tid_cm` FOREIGN KEY (`transaction_pk`)
    REFERENCES `transaction_start` (`transaction_pk`) ON DELETE SET NULL ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `transaction_energy` (
  `transaction_pk` int unsigned NOT NULL,
  `energy_wh` bigint DEFAULT NULL,
  `source` varchar(32) NOT NULL,
  `needs_review` tinyint(1) NOT NULL DEFAULT 0,
  `review_reasons` varchar(255) DEFAULT NULL,
  `revision` int NOT NULL,
  `calculated_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`transaction_pk`),
  CONSTRAINT `FK_transaction_energy_transaction_pk` FOREIGN KEY (`transaction_pk`)
    REFERENCES `transaction_start` (`transaction_pk`) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `charging_profile` (
  `charging_profile_pk` int NOT NULL AUTO_INCREMENT,
  `stack_level` int NOT NULL,
  `charging_profile_purpose` varchar(255) NOT NULL,
  `charging_profile_kind` varchar(255) NOT NULL,
  `recurrency_kind` varchar(255) DEFAULT NULL,
  `valid_from` timestamp(6) NULL DEFAULT NULL,
  `valid_to` timestamp(6) NULL DEFAULT NULL,
  `duration_in_seconds` int DEFAULT NULL,
  `start_schedule` timestamp(6) NULL DEFAULT NULL,
  `charging_rate_unit` varchar(255) NOT NULL,
  `min_charging_rate` decimal(15,1) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `note` text DEFAULT NULL,
  PRIMARY KEY (`charging_profile_pk`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `charging_schedule_period` (
  `charging_profile_pk` int NOT NULL,
  `start_period_in_seconds` int NOT NULL,
  `power_limit` decimal(15,1) NOT NULL,
  `number_phases` int DEFAULT NULL,
  UNIQUE KEY `UQ_charging_schedule_period` (`charging_profile_pk`, `start_period_in_seconds`),
  CONSTRAINT `FK_csp_charging_profile_pk` FOREIGN KEY (`charging_profile_pk`)
    REFERENCES `charging_profile` (`charging_profile_pk`) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `connector_charging_profile` (
  `evse_pk` int unsigned NOT NULL,
  `charging_profile_pk` int NOT NULL,
  UNIQUE KEY `UQ_connector_charging_profile` (`evse_pk`, `charging_profile_pk`),
  CONSTRAINT `FK_ccp_charging_profile_pk` FOREIGN KEY (`charging_profile_pk`)
    REFERENCES `charging_profile` (`charging_profile_pk`) ON DELETE NO ACTION ON UPDATE NO ACTION,
  CONSTRAINT `FK_ccp_connector_pk` FOREIGN KEY (`evse_pk`)
    REFERENCES `connector` (`connector_pk`) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `reservation` (
  `reservation_pk` int unsigned NOT NULL AUTO_INCREMENT,
  `evse_pk` int unsigned NOT NULL,
  `transaction_pk` int unsigned DEFAULT NULL,
  `id_tag` varchar(255) NOT NULL,
  `start_datetime` datetime DEFAULT NULL,
  `expiry_datetime` datetime DEFAULT NULL,
  `status` varchar(255) NOT NULL,
  PRIMARY KEY (`reservation_pk`),
  UNIQUE KEY `transaction_pk_UNIQUE` (`transaction_pk`),
  KEY `FK_idTag_r_idx` (`id_tag`),
  KEY `reservation_status_idx` (`status`),
  CONSTRAINT `FK_connector_pk_reserv` FOREIGN KEY (`evse_pk`)
    REFERENCES `connector` (`connector_pk`) ON DELETE CASCADE ON UPDATE NO ACTION,
  CONSTRAINT `FK_reservation_ocpp_tag_id_tag` FOREIGN KEY (`id_tag`)
    REFERENCES `ocpp_tag` (`id_tag`) ON DELETE CASCADE ON UPDATE NO ACTION,
  CONSTRAINT `FK_transaction_pk_r` FOREIGN KEY (`transaction_pk`)
    REFERENCES `transaction_start` (`transaction_pk`) ON DELETE NO ACTION ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `settings` (
  `app_id` varchar(40) NOT NULL,
  `heartbeat_interval_in_seconds` int DEFAULT NULL,
  `hours_to_expire` int DEFAULT NULL,
  `mail_enabled` tinyint(1) DEFAULT 0,
  `mail_host` varchar(255) DEFAULT NULL,
  `mail_username` varchar(255) DEFAULT NULL,
  `mail_password` varchar(255) DEFAULT NULL,
  `mail_from` varchar(255) DEFAULT NULL,
  `mail_protocol` varchar(255) DEFAULT 'smtp',
  `mail_port` int DEFAULT 25,
  `mail_recipients` text DEFAULT NULL,
  `notification_features` text DEFAULT NULL,
  PRIMARY KEY (`app_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `web_user` (
  `web_user_pk` int NOT NULL AUTO_INCREMENT,
  `username` varchar(500) NOT NULL,
  `password` varchar(500) NOT NULL,
  `api_token` varchar(500) DEFAULT NULL,
  `enabled` tinyint(1) NOT NULL,
  `authorities` json NOT NULL,
  PRIMARY KEY (`web_user_pk`),
  UNIQUE KEY `UQ_web_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- PARTE B — VIEWS OPERACIONAIS DO CSMS
-- ============================================================================

CREATE OR REPLACE VIEW `transaction` AS
SELECT
  `tx1`.`transaction_pk`,
  `tx1`.`evse_pk`,
  `tx1`.`id_tag`,
  `tx1`.`event_timestamp` AS `start_event_timestamp`,
  `tx1`.`start_timestamp`,
  `tx1`.`start_value`,
  `tx2`.`event_actor` AS `stop_event_actor`,
  `tx2`.`event_timestamp` AS `stop_event_timestamp`,
  `tx2`.`stop_timestamp`,
  `tx2`.`stop_value`,
  `tx2`.`stop_reason`
FROM `transaction_start` `tx1`
LEFT JOIN `transaction_stop` `tx2`
  ON `tx1`.`transaction_pk` = `tx2`.`transaction_pk`
  AND `tx2`.`event_timestamp` = (
    SELECT MAX(`s2`.`event_timestamp`)
    FROM `transaction_stop` `s2`
    WHERE `tx1`.`transaction_pk` = `s2`.`transaction_pk`
  );

CREATE OR REPLACE VIEW `ocpp_tag_activity` AS
SELECT
  `o`.`ocpp_tag_pk`,
  `o`.`id_tag`,
  `o`.`parent_id_tag`,
  `o`.`expiry_date`,
  `o`.`max_active_transaction_count`,
  `o`.`note`,
  COUNT(`t`.`id_tag`) AS `active_transaction_count`,
  CASE WHEN COUNT(`t`.`id_tag`) > 0 THEN 1 ELSE 0 END AS `in_transaction`,
  CASE WHEN `o`.`max_active_transaction_count` = 0 THEN 1 ELSE 0 END AS `blocked`
FROM `ocpp_tag` `o`
LEFT JOIN `transaction` `t`
  ON `o`.`id_tag` = `t`.`id_tag`
  AND `t`.`stop_timestamp` IS NULL
  AND `t`.`stop_value` IS NULL
GROUP BY
  `o`.`ocpp_tag_pk`,
  `o`.`id_tag`,
  `o`.`parent_id_tag`,
  `o`.`expiry_date`,
  `o`.`max_active_transaction_count`,
  `o`.`note`;

-- ============================================================================
-- PARTE C — TABELAS SATÉLITES COMERCIAIS DO PROJETO EV
-- (Não alteram as tabelas core do SteVe — compatível com AGENTS.md)
-- ============================================================================

CREATE TABLE IF NOT EXISTS `operator` (
  `operator_id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `tenant_id` bigint unsigned NOT NULL DEFAULT 1,
  `legal_name` varchar(255) NOT NULL,
  `trade_name` varchar(255) NOT NULL,
  `tax_id` varchar(32) NOT NULL COMMENT 'CNPJ sem formatação',
  `active` tinyint(1) NOT NULL DEFAULT 1,
  `created_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `updated_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`operator_id`),
  UNIQUE KEY `UQ_operator_tenant_tax_id` (`tenant_id`, `tax_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `location` (
  `location_id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `tenant_id` bigint unsigned NOT NULL DEFAULT 1,
  `operator_id` bigint unsigned NOT NULL,
  `name` varchar(255) NOT NULL,
  `address_pk` int DEFAULT NULL,
  `latitude` decimal(11,8) NOT NULL,
  `longitude` decimal(11,8) NOT NULL,
  `opening_hours` varchar(255) DEFAULT '24/7',
  `access_type` enum('PUBLIC','PRIVATE') NOT NULL DEFAULT 'PUBLIC',
  `max_power_kw` decimal(10,2) DEFAULT NULL,
  `active` tinyint(1) NOT NULL DEFAULT 1,
  `created_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `updated_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`location_id`),
  KEY `IDX_location_operator` (`operator_id`),
  CONSTRAINT `FK_location_operator` FOREIGN KEY (`operator_id`)
    REFERENCES `operator` (`operator_id`) ON DELETE RESTRICT ON UPDATE NO ACTION,
  CONSTRAINT `FK_location_address` FOREIGN KEY (`address_pk`)
    REFERENCES `address` (`address_pk`) ON DELETE SET NULL ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `charge_box_location` (
  `charge_box_id` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `location_id` bigint unsigned NOT NULL,
  `tenant_id` bigint unsigned NOT NULL DEFAULT 1,
  `assigned_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`charge_box_id`),
  KEY `IDX_cbl_location` (`location_id`),
  CONSTRAINT `FK_cbl_charge_box` FOREIGN KEY (`charge_box_id`)
    REFERENCES `charge_box` (`charge_box_id`) ON DELETE CASCADE ON UPDATE NO ACTION,
  CONSTRAINT `FK_cbl_location` FOREIGN KEY (`location_id`)
    REFERENCES `location` (`location_id`) ON DELETE RESTRICT ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `tariff` (
  `tariff_id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `tenant_id` bigint unsigned NOT NULL DEFAULT 1,
  `name` varchar(255) NOT NULL,
  `currency` char(3) NOT NULL DEFAULT 'BRL',
  `price_per_kwh` decimal(10,4) NOT NULL DEFAULT 0.0000,
  `price_per_minute` decimal(10,4) NOT NULL DEFAULT 0.0000,
  `session_fee` decimal(10,2) NOT NULL DEFAULT 0.00,
  `idle_fee_per_minute` decimal(10,4) NOT NULL DEFAULT 0.0000,
  `location_id` bigint unsigned DEFAULT NULL,
  `charge_box_id` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci DEFAULT NULL,
  `connector_id` int DEFAULT NULL,
  `active` tinyint(1) NOT NULL DEFAULT 1,
  `created_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`tariff_id`),
  KEY `IDX_tariff_location` (`location_id`),
  KEY `IDX_tariff_charge_box` (`charge_box_id`),
  CONSTRAINT `FK_tariff_location` FOREIGN KEY (`location_id`)
    REFERENCES `location` (`location_id`) ON DELETE CASCADE ON UPDATE NO ACTION,
  CONSTRAINT `FK_tariff_charge_box` FOREIGN KEY (`charge_box_id`)
    REFERENCES `charge_box` (`charge_box_id`) ON DELETE CASCADE ON UPDATE NO ACTION,
  CONSTRAINT `CHK_tariff_non_negative` CHECK (
    `price_per_kwh` >= 0 AND `price_per_minute` >= 0 AND `session_fee` >= 0 AND `idle_fee_per_minute` >= 0
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `charging_session_charge` (
  `charge_id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `tenant_id` bigint unsigned NOT NULL DEFAULT 1,
  `transaction_pk` int unsigned NOT NULL,
  `revision` int NOT NULL DEFAULT 1,
  `tariff_id` bigint unsigned DEFAULT NULL,
  `tariff_snapshot_json` json NOT NULL,
  `energy_wh` bigint DEFAULT NULL,
  `duration_seconds` int NOT NULL DEFAULT 0,
  `total_amount` decimal(12,2) DEFAULT NULL,
  `currency` char(3) NOT NULL DEFAULT 'BRL',
  `status` enum('CALCULATED','NEEDS_REVIEW','WAIVED','SUPERSEDED') NOT NULL,
  `calculated_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`charge_id`),
  UNIQUE KEY `UQ_charge_tx_revision` (`transaction_pk`, `revision`),
  KEY `IDX_charge_status` (`status`),
  CONSTRAINT `FK_charge_transaction` FOREIGN KEY (`transaction_pk`)
    REFERENCES `transaction_start` (`transaction_pk`) ON DELETE CASCADE ON UPDATE NO ACTION,
  CONSTRAINT `FK_charge_tariff` FOREIGN KEY (`tariff_id`)
    REFERENCES `tariff` (`tariff_id`) ON DELETE SET NULL ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `customer_account` (
  `customer_id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `tenant_id` bigint unsigned NOT NULL DEFAULT 1,
  `user_pk` int NOT NULL,
  `email` varchar(255) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `email_verified` tinyint(1) NOT NULL DEFAULT 0,
  `active` tinyint(1) NOT NULL DEFAULT 1,
  `created_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`customer_id`),
  UNIQUE KEY `UQ_customer_email` (`tenant_id`, `email`),
  UNIQUE KEY `UQ_customer_user_pk` (`user_pk`),
  CONSTRAINT `FK_customer_user` FOREIGN KEY (`user_pk`)
    REFERENCES `user` (`user_pk`) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `wallet` (
  `wallet_id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `customer_id` bigint unsigned NOT NULL,
  `currency` char(3) NOT NULL DEFAULT 'BRL',
  `balance` decimal(12,2) NOT NULL DEFAULT 0.00,
  `updated_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`wallet_id`),
  UNIQUE KEY `UQ_wallet_customer` (`customer_id`),
  CONSTRAINT `FK_wallet_customer` FOREIGN KEY (`customer_id`)
    REFERENCES `customer_account` (`customer_id`) ON DELETE CASCADE ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `wallet_ledger` (
  `entry_id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `wallet_id` bigint unsigned NOT NULL,
  `entry_type` enum('CREDIT','DEBIT','REFUND') NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `currency` char(3) NOT NULL DEFAULT 'BRL',
  `idempotency_key` varchar(128) NOT NULL,
  `reference_transaction_pk` int unsigned DEFAULT NULL,
  `description` varchar(255) NOT NULL,
  `created_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`entry_id`),
  UNIQUE KEY `UQ_wallet_idempotency` (`idempotency_key`),
  KEY `IDX_wallet_ledger_wallet` (`wallet_id`, `created_at`),
  CONSTRAINT `FK_ledger_wallet` FOREIGN KEY (`wallet_id`)
    REFERENCES `wallet` (`wallet_id`) ON DELETE CASCADE ON UPDATE NO ACTION,
  CONSTRAINT `FK_ledger_transaction` FOREIGN KEY (`reference_transaction_pk`)
    REFERENCES `transaction_start` (`transaction_pk`) ON DELETE SET NULL ON UPDATE NO ACTION
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;

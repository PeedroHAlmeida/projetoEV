-- ============================================================================
-- 03_seed_data.sql
-- Projeto EV — Carga inicial realista para desenvolvimento e testes (MySQL 8.4)
-- Idempotente (usa INSERT IGNORE / chaves fixas para poder reexecutar).
-- ============================================================================

USE `projetoev`;

SET NAMES utf8mb4;
SET time_zone = '+00:00';

-- 1. Configurações padrão do SteVe
INSERT IGNORE INTO `settings`
  (`app_id`, `heartbeat_interval_in_seconds`, `hours_to_expire`, `mail_enabled`, `mail_protocol`, `mail_port`)
VALUES
  ('U3RlY2tkb3NlblZlcndhbHR1bmc=', 300, 1, 0, 'smtp', 25);

-- 2. Endereços (Locais e Motoristas)
INSERT IGNORE INTO `address` (`address_pk`, `street`, `house_number`, `zip_code`, `city`, `country`) VALUES
  (1, 'Av. Paulista', '1578', '01310-200', 'São Paulo', 'BR'),
  (2, 'Rod. dos Bandeirantes', 'Km 58', '13214-000', 'Jundiaí', 'BR'),
  (3, 'Rua Oscar Freire', '420', '01426-000', 'São Paulo', 'BR');

-- 3. Operador comercial e Locais (Sites)
INSERT IGNORE INTO `operator` (`operator_id`, `tenant_id`, `legal_name`, `trade_name`, `tax_id`, `active`) VALUES
  (1, 1, 'Projeto EV Mobilidade Elétrica Ltda', 'Projeto EV Charge', '12345678000199', 1);

INSERT IGNORE INTO `location`
  (`location_id`, `tenant_id`, `operator_id`, `name`, `address_pk`, `latitude`, `longitude`, `opening_hours`, `access_type`, `max_power_kw`, `active`)
VALUES
  (1, 1, 1, 'Eletroposto Paulista Mall', 1, -23.56141400, -46.65588190, '06:00-23:00', 'PUBLIC', 150.00, 1),
  (2, 1, 1, 'Parada Rápida Bandeirantes Km 58', 2, -23.18570800, -46.89780600, '24/7', 'PUBLIC', 300.00, 1);

-- 4. Estações de recarga (Charge Boxes) + Vínculo com Locais
INSERT IGNORE INTO `charge_box`
  (`charge_box_pk`, `charge_box_id`, `ocpp_protocol`, `registration_status`, `charge_point_vendor`, `charge_point_model`, `fw_version`, `last_heartbeat_timestamp`, `description`, `address_pk`, `security_profile`)
VALUES
  (1, 'EV-SP-AC-001', 'ocpp1.6J', 'Accepted', 'WEG', 'WEMOB Parking 22kW', '1.8.4', UTC_TIMESTAMP(6), 'Carregador AC 22kW — Subsolo G1', 1, 1),
  (2, 'EV-SP-DC-002', 'ocpp1.6J', 'Accepted', 'ABB', 'Terra 124 DC 120kW', '2.3.1', UTC_TIMESTAMP(6), 'Carregador Rápido DC 120kW — Rodovia', 2, 2),
  (3, 'EV-SP-AC-003', 'ocpp1.6J', 'Accepted', 'Intelbras', 'CVE Pro 22kW', '1.4.0', DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 2 HOUR), 'Carregador AC 22kW — Offline teste', 1, 1);

INSERT IGNORE INTO `charge_box_location` (`charge_box_id`, `location_id`, `tenant_id`) VALUES
  ('EV-SP-AC-001', 1, 1),
  ('EV-SP-DC-002', 2, 1),
  ('EV-SP-AC-003', 1, 1);

-- 5. Conectores, EVSEs (modelo OCPP 1.6/2.0.1 do SteVe 3.15) e Status atual
INSERT IGNORE INTO `connector` (`connector_pk`, `charge_box_id`, `connector_id`) VALUES
  (1, 'EV-SP-AC-001', 0),
  (2, 'EV-SP-AC-001', 1),
  (3, 'EV-SP-AC-001', 2),
  (4, 'EV-SP-DC-002', 0),
  (5, 'EV-SP-DC-002', 1),
  (6, 'EV-SP-DC-002', 2),
  (7, 'EV-SP-AC-003', 1);

INSERT IGNORE INTO `evse` (`evse_pk`, `charge_box_id`, `evse_id`, `topology_source`) VALUES
  (1, 'EV-SP-AC-001', 0, 'ocpp1'),
  (2, 'EV-SP-AC-001', 1, 'ocpp1'),
  (3, 'EV-SP-AC-001', 2, 'ocpp1'),
  (4, 'EV-SP-DC-002', 0, 'ocpp1'),
  (5, 'EV-SP-DC-002', 1, 'ocpp1'),
  (6, 'EV-SP-DC-002', 2, 'ocpp1'),
  (7, 'EV-SP-AC-003', 1, 'ocpp1');

INSERT IGNORE INTO `connector_status` (`evse_pk`, `status_timestamp`, `status`, `error_code`) VALUES
  (2, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 10 MINUTE), 'Available', 'NoError'),
  (3, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 15 MINUTE), 'Charging', 'NoError'),
  (5, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 5 MINUTE), 'Available', 'NoError'),
  (6, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 30 MINUTE), 'Faulted', 'ConnectorLockFailure'),
  (7, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 2 HOUR), 'Unavailable', 'NoError');

-- 6. Usuários OCPP (Motoristas) e Tags RFID
INSERT IGNORE INTO `user` (`user_pk`, `address_pk`, `first_name`, `last_name`, `phone`, `e_mail`, `note`) VALUES
  (1, 3, 'Ana', 'Silva', '+5511999990001', 'ana.silva@exemplo.com.br', 'Motorista teste pré-pago'),
  (2, 3, 'Carlos', 'Oliveira', '+5511999990002', 'carlos.oliveira@exemplo.com.br', 'Motorista frota teste');

INSERT IGNORE INTO `ocpp_tag` (`ocpp_tag_pk`, `id_tag`, `parent_id_tag`, `expiry_date`, `max_active_transaction_count`, `note`) VALUES
  (1, 'TAG-FROTA-01', NULL, '2028-12-31 23:59:59', 5, 'Tag pai da frota teste'),
  (2, 'RFID-ANA-001', NULL, '2028-12-31 23:59:59', 1, 'Cartão RFID Ana'),
  (3, 'RFID-CARLOS-002', 'TAG-FROTA-01', '2028-12-31 23:59:59', 1, 'Cartão RFID Carlos'),
  (4, 'RFID-BLOQ-999', NULL, '2028-12-31 23:59:59', 0, 'Tag bloqueada para teste');

INSERT IGNORE INTO `user_ocpp_tag` (`user_pk`, `ocpp_tag_pk`) VALUES
  (1, 2),
  (2, 3);

-- 7. Contas de motorista e Carteiras pré-pagas (hash BCrypt placeholder para dev)
INSERT IGNORE INTO `customer_account` (`customer_id`, `tenant_id`, `user_pk`, `email`, `password_hash`, `email_verified`, `active`) VALUES
  (1, 1, 1, 'ana.silva@exemplo.com.br', '$2a$10$7EqJtq98hPqEX7fNZaFWoOHi6M1y8dG6eF9xJ6lA3zQ7P8wK2xV6W', 1, 1),
  (2, 1, 2, 'carlos.oliveira@exemplo.com.br', '$2a$10$7EqJtq98hPqEX7fNZaFWoOHi6M1y8dG6eF9xJ6lA3zQ7P8wK2xV6W', 1, 1);

INSERT IGNORE INTO `wallet` (`wallet_id`, `customer_id`, `currency`, `balance`) VALUES
  (1, 1, 'BRL', 120.50),
  (2, 2, 'BRL', 45.00);

-- 8. Tarifas comerciais (AC e DC)
INSERT IGNORE INTO `tariff`
  (`tariff_id`, `tenant_id`, `name`, `currency`, `price_per_kwh`, `price_per_minute`, `session_fee`, `idle_fee_per_minute`, `location_id`, `charge_box_id`, `active`)
VALUES
  (1, 1, 'Tarifa AC Shopping (R$ 1,85/kWh)', 'BRL', 1.8500, 0.0000, 2.00, 0.2500, 1, NULL, 1),
  (2, 1, 'Tarifa DC Rápida Rodovia (R$ 2,60/kWh)', 'BRL', 2.6000, 0.0000, 5.00, 0.5000, 2, 'EV-SP-DC-002', 1);

-- 9. Perfil de Smart Charging (limite 22 kW)
INSERT IGNORE INTO `charging_profile`
  (`charging_profile_pk`, `stack_level`, `charging_profile_purpose`, `charging_profile_kind`, `charging_rate_unit`, `description`)
VALUES
  (1, 1, 'TxDefaultProfile', 'Absolute', 'W', 'Limite padrão 22kW para AC');

INSERT IGNORE INTO `charging_schedule_period` (`charging_profile_pk`, `start_period_in_seconds`, `power_limit`, `number_phases`) VALUES
  (1, 0, 22000.0, 3);

INSERT IGNORE INTO `connector_charging_profile` (`evse_pk`, `charging_profile_pk`) VALUES
  (2, 1),
  (3, 1);

-- 10. Transações OCPP (2 encerradas normais, 1 encerrada para revisão, 1 ativa/aberta)
INSERT IGNORE INTO `transaction_start` (`transaction_pk`, `event_timestamp`, `evse_pk`, `id_tag`, `start_timestamp`, `start_value`) VALUES
  (1001, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 5 HOUR), 2, 'RFID-ANA-001', DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 5 HOUR), '10000'),
  (1002, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 3 HOUR), 5, 'RFID-CARLOS-002', DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 3 HOUR), '50000'),
  (1003, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 2 HOUR), 2, 'RFID-ANA-001', DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 2 HOUR), '28500'),
  (1004, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 25 MINUTE), 3, 'RFID-ANA-001', DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 25 MINUTE), '40000');

INSERT IGNORE INTO `transaction_stop` (`transaction_pk`, `event_timestamp`, `event_actor`, `stop_timestamp`, `stop_value`, `stop_reason`) VALUES
  (1001, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 4 HOUR), 'station', DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 4 HOUR), '28500', 'Local'),
  (1002, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 2 HOUR), 'station', DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 2 HOUR), '92000', 'EVDisconnected'),
  (1003, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 1 HOUR), 'manual', DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 1 HOUR), '28500', NULL);

-- 11. Medições (MeterValues) e Energia calculada (transaction_energy — B-02)
INSERT IGNORE INTO `connector_meter_value` (`evse_pk`, `transaction_pk`, `value_timestamp`, `value`, `reading_context`, `format`, `measurand`, `unit`) VALUES
  (2, 1001, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 270 MINUTE), '19250', 'Sample.Periodic', 'Raw', 'Energy.Active.Import.Register', 'Wh'),
  (5, 1002, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 150 MINUTE), '71000', 'Sample.Periodic', 'Raw', 'Energy.Active.Import.Register', 'Wh'),
  (3, 1004, DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 10 MINUTE), '44200', 'Sample.Periodic', 'Raw', 'Energy.Active.Import.Register', 'Wh');

INSERT IGNORE INTO `transaction_energy` (`transaction_pk`, `energy_wh`, `source`, `needs_review`, `review_reasons`, `revision`) VALUES
  (1001, 18500, 'STOP_MINUS_START', 0, NULL, 1),
  (1002, 42000, 'STOP_MINUS_START', 0, NULL, 1),
  (1003, NULL, 'UNKNOWN', 1, 'MANUAL_STOP_WITHOUT_METER_VALUES', 1);

-- 12. Cobranças por sessão (snapshot imutável da tarifa) e Lançamentos na carteira
INSERT IGNORE INTO `charging_session_charge`
  (`charge_id`, `tenant_id`, `transaction_pk`, `revision`, `tariff_id`, `tariff_snapshot_json`, `energy_wh`, `duration_seconds`, `total_amount`, `currency`, `status`)
VALUES
  (1, 1, 1001, 1, 1, JSON_OBJECT('name', 'Tarifa AC Shopping', 'pricePerKwh', 1.85, 'sessionFee', 2.00), 18500, 3600, 36.23, 'BRL', 'CALCULATED'),
  (2, 1, 1002, 1, 2, JSON_OBJECT('name', 'Tarifa DC Rápida Rodovia', 'pricePerKwh', 2.60, 'sessionFee', 5.00), 42000, 3600, 114.20, 'BRL', 'CALCULATED'),
  (3, 1, 1003, 1, 1, JSON_OBJECT('name', 'Tarifa AC Shopping', 'pricePerKwh', 1.85, 'sessionFee', 2.00), NULL, 3600, NULL, 'BRL', 'NEEDS_REVIEW');

INSERT IGNORE INTO `wallet_ledger`
  (`entry_id`, `wallet_id`, `entry_type`, `amount`, `currency`, `idempotency_key`, `reference_transaction_pk`, `description`)
VALUES
  (1, 1, 'CREDIT', 156.73, 'BRL', 'pix-topup-demo-001', NULL, 'Recarga inicial via Pix'),
  (2, 1, 'DEBIT', 36.23, 'BRL', 'charge-tx-1001-rev-1', 1001, 'Cobrança recarga #1001 — Eletroposto Paulista Mall'),
  (3, 2, 'CREDIT', 159.20, 'BRL', 'pix-topup-demo-002', NULL, 'Recarga inicial via Pix'),
  (4, 2, 'DEBIT', 114.20, 'BRL', 'charge-tx-1002-rev-1', 1002, 'Cobrança recarga #1002 — Parada Rápida Bandeirantes');

-- 13. Reserva ativa de exemplo
INSERT IGNORE INTO `reservation` (`reservation_pk`, `evse_pk`, `transaction_pk`, `id_tag`, `start_datetime`, `expiry_datetime`, `status`) VALUES
  (1, 5, NULL, 'RFID-CARLOS-002', UTC_TIMESTAMP(), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 30 MINUTE), 'ACCEPTED');

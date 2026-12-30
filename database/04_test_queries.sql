-- ============================================================================
-- 04_test_queries.sql
-- Projeto EV — Consultas de validação de schema, relacionamentos, energia,
-- receita, disponibilidade e integridade da carteira (MySQL 8.4)
-- ============================================================================

USE `projetoev`;

-- 1. Volumetria geral das tabelas principais
SELECT 'address' AS tabela, COUNT(*) AS total FROM address
UNION ALL SELECT 'operator', COUNT(*) FROM operator
UNION ALL SELECT 'location', COUNT(*) FROM location
UNION ALL SELECT 'charge_box', COUNT(*) FROM charge_box
UNION ALL SELECT 'charge_box_location', COUNT(*) FROM charge_box_location
UNION ALL SELECT 'connector', COUNT(*) FROM connector
UNION ALL SELECT 'user', COUNT(*) FROM user
UNION ALL SELECT 'ocpp_tag', COUNT(*) FROM ocpp_tag
UNION ALL SELECT 'transaction_start', COUNT(*) FROM transaction_start
UNION ALL SELECT 'transaction_stop', COUNT(*) FROM transaction_stop
UNION ALL SELECT 'transaction_energy', COUNT(*) FROM transaction_energy
UNION ALL SELECT 'tariff', COUNT(*) FROM tariff
UNION ALL SELECT 'charging_session_charge', COUNT(*) FROM charging_session_charge
UNION ALL SELECT 'wallet', COUNT(*) FROM wallet
UNION ALL SELECT 'wallet_ledger', COUNT(*) FROM wallet_ledger;

-- 2. Estações vinculadas a Locais e Operador (JOIN comercial + núcleo OCPP)
SELECT
  o.trade_name AS operador,
  l.name AS local_recarga,
  cb.charge_box_id,
  cb.charge_point_vendor AS fabricante,
  cb.charge_point_model AS modelo,
  cb.security_profile AS perfil_seguranca,
  cb.last_heartbeat_timestamp
FROM charge_box cb
JOIN charge_box_location cbl ON cbl.charge_box_id = cb.charge_box_id
JOIN location l ON l.location_id = cbl.location_id
JOIN operator o ON o.operator_id = l.operator_id
ORDER BY l.name, cb.charge_box_id;

-- 3. Último status de cada conector/EVSE por estação
SELECT
  cb.charge_box_id,
  e.evse_id AS connector_id,
  cs.status,
  cs.error_code,
  cs.status_timestamp
FROM evse e
JOIN charge_box cb ON cb.charge_box_id = e.charge_box_id
JOIN connector_status cs ON cs.evse_pk = e.evse_pk
WHERE e.evse_id > 0
  AND cs.status_timestamp = (
    SELECT MAX(cs2.status_timestamp)
    FROM connector_status cs2
    WHERE cs2.evse_pk = e.evse_pk
  )
ORDER BY cb.charge_box_id, e.evse_id;

-- 4. Visão completa de transações: estação, local, motorista, energia (kWh) e cobrança (BRL)
SELECT
  t.transaction_pk,
  l.name AS local_recarga,
  e.charge_box_id,
  e.evse_id AS connector_id,
  CONCAT(u.first_name, ' ', u.last_name) AS motorista,
  t.id_tag,
  t.start_timestamp,
  t.stop_timestamp,
  ROUND(te.energy_wh / 1000.0, 3) AS energia_kwh,
  te.needs_review AS revisao_energia,
  csc.total_amount AS valor_brl,
  csc.status AS status_cobranca
FROM `transaction` t
JOIN evse e ON e.evse_pk = t.evse_pk
LEFT JOIN charge_box_location cbl ON cbl.charge_box_id = e.charge_box_id
LEFT JOIN location l ON l.location_id = cbl.location_id
LEFT JOIN ocpp_tag ot ON ot.id_tag = t.id_tag
LEFT JOIN user_ocpp_tag uot ON uot.ocpp_tag_pk = ot.ocpp_tag_pk
LEFT JOIN `user` u ON u.user_pk = uot.user_pk
LEFT JOIN transaction_energy te ON te.transaction_pk = t.transaction_pk
LEFT JOIN charging_session_charge csc ON csc.transaction_pk = t.transaction_pk
ORDER BY t.transaction_pk;

-- 5. Relatório agregado de Energia (kWh) e Receita (BRL) por Local (somente sessões válidas)
SELECT
  l.name AS local_recarga,
  COUNT(csc.charge_id) AS sessoes_cobradas,
  ROUND(SUM(te.energy_wh) / 1000.0, 3) AS total_kwh,
  SUM(csc.total_amount) AS receita_total_brl,
  ROUND(AVG(csc.total_amount), 2) AS ticket_medio_brl
FROM charging_session_charge csc
JOIN transaction_energy te ON te.transaction_pk = csc.transaction_pk
JOIN transaction_start ts ON ts.transaction_pk = csc.transaction_pk
JOIN evse e ON e.evse_pk = ts.evse_pk
JOIN charge_box_location cbl ON cbl.charge_box_id = e.charge_box_id
JOIN location l ON l.location_id = cbl.location_id
WHERE csc.status = 'CALCULATED'
  AND te.energy_wh IS NOT NULL
GROUP BY l.location_id, l.name;

-- 6. Auditoria operacional: transações abertas (ativas ou potenciais órfãs)
SELECT
  t.transaction_pk,
  e.charge_box_id,
  e.evse_id AS connector_id,
  t.id_tag,
  t.start_timestamp,
  TIMESTAMPDIFF(MINUTE, t.start_timestamp, UTC_TIMESTAMP()) AS minutos_aberta
FROM `transaction` t
JOIN evse e ON e.evse_pk = t.evse_pk
WHERE t.stop_timestamp IS NULL;

-- 7. Auditoria de energia: transações marcadas para revisão (energy_wh NULL ou suspeita)
SELECT
  te.transaction_pk,
  te.energy_wh,
  te.source,
  te.review_reasons,
  csc.status AS status_cobranca
FROM transaction_energy te
LEFT JOIN charging_session_charge csc ON csc.transaction_pk = te.transaction_pk
WHERE te.needs_review = 1 OR te.energy_wh IS NULL;

-- 8. Conciliação da carteira: saldo gravado vs soma imutável do razão (wallet_ledger)
SELECT
  ca.email,
  w.balance AS saldo_atual_brl,
  SUM(CASE WHEN wl.entry_type IN ('CREDIT', 'REFUND') THEN wl.amount ELSE -wl.amount END) AS saldo_calculado_ledger_brl,
  (w.balance - SUM(CASE WHEN wl.entry_type IN ('CREDIT', 'REFUND') THEN wl.amount ELSE -wl.amount END)) AS diferenca_brl
FROM wallet w
JOIN customer_account ca ON ca.customer_id = w.customer_id
JOIN wallet_ledger wl ON wl.wallet_id = w.wallet_id
GROUP BY w.wallet_id, ca.email, w.balance;

-- 9. Atividade das tags RFID (view ocpp_tag_activity)
SELECT
  id_tag,
  parent_id_tag,
  active_transaction_count,
  in_transaction,
  blocked
FROM ocpp_tag_activity
ORDER BY id_tag;

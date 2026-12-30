-- ============================================================================
-- 01_create_database.sql
-- Projeto EV — Criação do banco de dados MySQL 8.4 próprio e usuário dedicado
-- Executar como usuário administrador (root) no MySQL 8.4.
-- ============================================================================

SET NAMES utf8mb4;
SET time_zone = '+00:00';

-- 1. Banco principal de desenvolvimento do Projeto EV
CREATE DATABASE IF NOT EXISTS `projetoev`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- 2. Banco separado para testes automatizados (*IT)
CREATE DATABASE IF NOT EXISTS `projetoev_test`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- 3. Usuário dedicado da aplicação (privilégio mínimo restrito aos bancos do projeto)
--    OBS: Altere a senha antes de usar fora do ambiente local de desenvolvimento.
CREATE USER IF NOT EXISTS 'projetoev_app'@'localhost'
  IDENTIFIED BY 'ProjetoEvDev#2026';

CREATE USER IF NOT EXISTS 'projetoev_app'@'127.0.0.1'
  IDENTIFIED BY 'ProjetoEvDev#2026';

GRANT ALL PRIVILEGES ON `projetoev`.* TO 'projetoev_app'@'localhost';
GRANT ALL PRIVILEGES ON `projetoev`.* TO 'projetoev_app'@'127.0.0.1';

GRANT ALL PRIVILEGES ON `projetoev_test`.* TO 'projetoev_app'@'localhost';
GRANT ALL PRIVILEGES ON `projetoev_test`.* TO 'projetoev_app'@'127.0.0.1';

FLUSH PRIVILEGES;

-- Verificação rápida
SELECT SCHEMA_NAME, DEFAULT_CHARACTER_SET_NAME, DEFAULT_COLLATION_NAME
FROM information_schema.SCHEMATA
WHERE SCHEMA_NAME IN ('projetoev', 'projetoev_test');

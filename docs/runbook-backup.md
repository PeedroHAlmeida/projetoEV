# Runbook de Backup e Restauração — MySQL 8.4 (D-04)

**Metas operacionais:** `RPO <= 15 min` (dump diário + binlog/PITR) | `RTO <= 1 h` | **Timezone:** sempre `UTC (+00:00)`.

---

## 1. Requisitos do Servidor MySQL 8.4
Garanta no `my.cnf` / `my.ini` de produção:
```ini
[mysqld]
default-time-zone = '+00:00'
log-bin = mysql-bin
binlog_format = ROW
binlog_expire_logs_seconds = 604800
```

## 2. Executar Backup Manual ou Agendado
```powershell
.\infra\backup\backup-mysql.ps1 -BackupDir "D:\backups\projetoev" -RetentionDays 14
```
- O script usa `--single-transaction` (sem travar tabelas InnoDB) e nunca expõe senha na linha de comando (`MYSQL_PWD` temporário removido no `finally`).
- Em produção, criptografe o `.zip` antes de enviar para S3/GCS/Blob Storage (ex.: `age`, GPG ou SSE-KMS).

## 3. Procedimento de Restauração (Disaster Recovery / Teste Periódico)
1. **Descompacte o backup:**
   ```powershell
   Expand-Archive -Path "D:\backups\projetoev\projetoev_20261230_120000Z.sql.zip" -DestinationPath ".\restore_tmp" -Force
   ```
2. **Crie um schema limpo de validação ou restaure o alvo:**
   ```powershell
   $env:MYSQL_PWD = "<SENHA_ADMIN>"
   & "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u root -e "CREATE DATABASE IF NOT EXISTS projetoev_restore CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
   Get-Content -Raw ".\restore_tmp\projetoev_20261230_120000Z.sql" | & "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u root projetoev_restore
   Remove-Item Env:MYSQL_PWD
   ```
3. **Point-in-Time Recovery (PITR) com binlog (opcional):**
   ```powershell
   mysqlbinlog --stop-datetime="2026-12-30 14:45:00" mysql-bin.000012 | mysql -u root -p projetoev_restore
   ```
4. **Validação pós-restauração:** rode [database/04_test_queries.sql](file:///c:/Users/guilh/Downloads/Projeto%20ev/database/04_test_queries.sql) e confirme contagens e conciliação de carteira (`diferenca_brl = 0.00`).

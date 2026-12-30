# ==============================================================================
# Projeto EV — Script de Backup Automatizado MySQL 8.4 (Dump + Retenção) (D-04)
# Uso: .\infra\backup\backup-mysql.ps1 -BackupDir "C:\backups\projetoev"
# Lê DB_HOST, DB_PORT, DB_SCHEMA, DB_BACKUP_USER e DB_BACKUP_PASSWORD do ambiente.
# ==============================================================================
param(
    [string]$BackupDir = ".\backups",
    [int]$RetentionDays = 14
)

$ErrorActionPreference = "Stop"

$hostName = if ($env:DB_IP) { $env:DB_IP } else { "127.0.0.1" }
$port = if ($env:DB_PORT) { $env:DB_PORT } else { "3306" }
$schema = if ($env:DB_SCHEMA) { $env:DB_SCHEMA } else { "projetoev" }
$user = if ($env:DB_BACKUP_USER) { $env:DB_BACKUP_USER } else { $env:DB_USER }
$pass = if ($env:DB_BACKUP_PASSWORD) { $env:DB_BACKUP_PASSWORD } else { $env:DB_PASSWORD }

if (-not $user -or -not $pass) {
    throw "Defina DB_USER/DB_PASSWORD (ou DB_BACKUP_USER/DB_BACKUP_PASSWORD) no ambiente antes de rodar o backup."
}

New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
$timestamp = (Get-Date).ToUniversalTime().ToString("yyyyMMdd_HHmmssZ")
$dumpFile = Join-Path $BackupDir "${schema}_${timestamp}.sql"
$zipFile = "${dumpFile}.zip"

$mysqldump = "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysqldump.exe"
if (-not (Test-Path $mysqldump)) {
    $mysqldump = "mysqldump"
}

$env:MYSQL_PWD = $pass
try {
    & $mysqldump --host=$hostName --port=$port --user=$user `
        --single-transaction --routines --triggers --events `
        --default-character-set=utf8mb4 --set-gtid-purged=OFF `
        --source-data=2 $schema > $dumpFile
    if ($LASTEXITCODE -ne 0) { throw "Falha no mysqldump (exit $LASTEXITCODE)." }
} finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}

Compress-Archive -Path $dumpFile -DestinationPath $zipFile -Force
Remove-Item -Force $dumpFile

# Retenção automática
Get-ChildItem -Path $BackupDir -Filter "${schema}_*.sql.zip" |
    Where-Object { $_.LastWriteTimeUtc -lt (Get-Date).ToUniversalTime().AddDays(-$RetentionDays) } |
    Remove-Item -Force

Write-Host "Backup concluído com sucesso: $zipFile" -ForegroundColor Green

# Script de execução local (perfil dev + MySQL 8.4 próprio: projetoev)
# Uso: .\run-dev.ps1  (ou .\run-dev.ps1 -Rebuild para recompilar antes de subir)
param(
    [switch]$Rebuild
)

$ErrorActionPreference = "Stop"

# Carrega variáveis do arquivo .env local, se existir
if (Test-Path ".env") {
    Get-Content ".env" | ForEach-Object {
        if ($_ -match '^\s*([^#][^=]*?)\s*=\s*(.*)\s*$') {
            [Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), "Process")
        }
    }
}

if (-not $env:JAVA_HOME) {
    $env:JAVA_HOME = [Environment]::GetEnvironmentVariable("JAVA_HOME", "User")
}
if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
    $found = Get-ChildItem "$env:USERPROFILE\.jdks" -Directory -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -like "jdk-25*" } |
        Select-Object -First 1
    if ($found) {
        $env:JAVA_HOME = $found.FullName
    } else {
        Write-Error "Java 25 não encontrado. Defina JAVA_HOME apontando para um JDK 25."
    }
}
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

if ($Rebuild -or -not (Test-Path "target\steve.war")) {
    Write-Host "Compilando Projeto EV (perfil dev + MySQL 8.4)..." -ForegroundColor Cyan
    .\mvnw.cmd "-Pdev,mysql" package
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

Write-Host "Subindo Projeto EV em http://127.0.0.1:8080/manager ..." -ForegroundColor Green
& "$env:JAVA_HOME\bin\java.exe" -jar "target\steve.war" "--spring.datasource.url=jdbc:mysql://localhost:3306/projetoev?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true"

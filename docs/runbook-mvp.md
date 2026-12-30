# Runbook Operacional do MVP — Projeto EV

## 1. Requisitos de Infraestrutura
- **Java:** Eclipse Temurin 25 (`JAVA_HOME` configurado).
- **Banco de Dados:** MySQL 8.4 (schema `projetoev`, timezone UTC obrigatório).
- **Proxy Reverso:** Nginx (`infra/proxy/nginx.conf`) ou Kubernetes Ingress (`k8s/yaml/Ingress.yaml`) com TLS 1.2/1.3 e suporte a WebSocket de longa duração.

## 2. Subida Local (Windows PowerShell)
```powershell
.\run-dev.ps1
```
Ou via Docker multi-stage (usuário não-root `steve`):
```powershell
docker build -t projetoev-csms:local .
```

## 3. Variáveis de Ambiente Obrigatórias em Produção
Consulte `.env.example` e `docs/configuracao-ambiente.md`:
- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`
- `STEVE_ADMIN_USER`, `STEVE_ADMIN_PASSWORD` *(proibido `admin/1234` em `prod`)*
- `DRIVER_JWT_SECRET` *(mínimo 32 bytes aleatórios)*
- `PAYMENT_WEBHOOK_SECRET` *(segredo HMAC do gateway)*
- `BILLING_CREDIT_CHECK_ENABLED` *(padrão `false`; ativar somente após ativação comercial)*

## 4. Observabilidade e Healthchecks (`B-10`)
- **Liveness / Readiness:** `GET /steve/actuator/health/liveness` e `GET /steve/actuator/health/readiness` (públicos para orquestrador).
- **Métricas Prometheus:** `GET /steve/actuator/prometheus` (restrito ao papel `ADMIN`).
- **Logs Estruturados:** JSON ECS com `chargeBoxId` no MDC e zero PII em claro.

## 5. Backup, Restauração e Incidentes (`D-04`)
- Script automatizado: `infra/backup/backup-mysql.ps1`.
- Procedimento de restauração e metas RPO/RTO: `docs/runbook-backup.md`.
- **Rotação de segredos:** Atualize `DRIVER_JWT_SECRET` / `PAYMENT_WEBHOOK_SECRET` no secret manager e reinicie os pods com rolling update.

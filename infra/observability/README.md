# Observabilidade Base — Projeto EV (D-03)

Esta pasta contém a stack base de **Prometheus + Grafana** e a configuração de logs estruturados em **JSON (ECS)** para homologação e produção.

## 1. Logs Estruturados (JSON)
- Nos perfis `docker`, `kubernetes` e `prod`, o Logback (`logback-spring-docker.xml` e `logback-spring-prod.xml`) usa `StructuredLogEncoder` nativo do Spring Boot no formato **ECS JSON**.
- No perfil `dev` (`logback-spring-dev.xml`), os logs continuam em texto legível para desenvolvimento local.
- Campos MDC (como `chargeBoxId`, adicionado na tarefa `B-10`) são incluídos automaticamente no JSON sem alterações adicionais.

## 2. Subir Prometheus + Grafana Localmente
1. Defina `GRAFANA_ADMIN_USER` e `GRAFANA_ADMIN_PASSWORD` no seu `.env`.
2. Execute:
   ```powershell
   docker compose -f infra/observability/docker-compose.observability.yml up -d
   ```
3. Acesse localmente (expostos apenas em `127.0.0.1` por segurança):
   - **Prometheus:** `http://127.0.0.1:9090`
   - **Grafana:** `http://127.0.0.1:3000` (datasource `Prometheus` já provisionado automaticamente)

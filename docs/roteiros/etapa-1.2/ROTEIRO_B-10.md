# Roteiro de Resolução para IA — B-10: Healthcheck e Métricas Prometheus do Servidor

**Etapa:** 1.2 (MVP) | **Escopo:** `[OCPP]` | **Prioridade:** Alta | **Dependências:** `D-02` (`pom.xml` estabilizado)

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (Seção 4 — proteção de endpoints de gestão e zero PII nos logs).
2. `planejamento/INTEGRACAO.txt` (seções 3 e 5 — `CF-01` para `pom.xml`, `CF-04` para rotas em `SecurityConfiguration`).
3. `planejamento/GRUPO_B.txt` (tarefa `B-10`).
4. Arquivos-alvo: novo pacote `observability/`, `ocpp/ws/WebSocketEndpoint.java`, `ocpp/ws/pipeline/*`, `ocpp/soap/*Interceptor.java`.

## 2. Objetivo & Fronteiras
- **Fazer:** Adicionar Spring Boot Actuator (`/actuator/health/liveness` e `/actuator/health/readiness` refletindo banco e camada WS), métricas Micrometer/Prometheus (estações conectadas, mensagens por ação, latência, erros OCPP, tarefas pendentes) e MDC com `chargeBoxId` nos logs OCPP.
- **NÃO fazer:** Não configure Prometheus/Grafana ou logback JSON (já coberto na `D-03`). Não exponha `/actuator/**` publicamente sem proteção explícita em `SecurityConfiguration`.

## 3. Passo a Passo (Ordens Simples)
1. **Adicionar dependências (após `D-02`):** Inclua `spring-boot-starter-actuator` e `micrometer-registry-prometheus` no `pom.xml`.
2. **Configurar probes no `application.yml`:** Exponha apenas `health` (com `probes.enabled=true`) e `prometheus` no bloco adequado (ou em porta de gerenciamento separada), mantendo demais endpoints do Actuator desabilitados.
3. **Criar HealthIndicators customizados em `observability/`:** Verifique conectividade com o banco e estado da camada WebSocket/canais OCPP para `readiness`.
4. **Instrumentar métricas OCPP:** Registre gauges/counters/timers Micrometer para:
   - `steve_ocpp_stations_connected` (gauge)
   - `steve_ocpp_messages_total` (counter por versão, transporte, ação e status)
   - `steve_ocpp_message_duration_seconds` (timer)
   - `steve_ocpp_tasks_pending` (gauge)
5. **Adicionar MDC com `chargeBoxId`:** Popule `MDC.put("chargeBoxId", ...)` na entrada do pipeline WS/SOAP e garanta limpeza obrigatória em bloco `finally` para não vazar contexto entre threads.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Apenas `health` e `prometheus` expostos (nunca `env`, `heapdump`, `beans` ou `mappings` em produção).
- [ ] Endpoint `/actuator/prometheus` protegido (protegido em `SecurityConfiguration` ou porta interna).
- [ ] Nenhuma tag de métrica com alta cardinalidade não controlada (ex.: não colocar `idTag` ou `transactionPk` como label Prometheus).
- [ ] MDC sempre limpo em `finally` e sem dados pessoais (PII).

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Nomes de métricas claros, em snake_case com prefixo `steve_ocpp_*` e descrição (`description(...)`).
- [ ] Probes `liveness` e `readiness` prontas para Docker/Kubernetes.

## 6. Validação & Critério de Conclusão
- `/actuator/health/readiness` reflete queda do banco e estado WS (coberto por teste).
- `/actuator/prometheus` retorna todas as métricas esperadas com valores reais durante teste com simulador.

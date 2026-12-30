# Runbook de Alta Disponibilidade e Recuperação de Desastre (DR) — Projeto EV (D-19 / D-20)

## Metas de Continuidade
- **RPO:** ≤ 15 minutos (GTID + binlog contínuo + snapshot cross-region).
- **RTO:** < 2 horas (reconstrução completa via Terraform + Helm Chart `k8s/helm/projetoev`).

## Procedimento de Failover
1. Promova a réplica MySQL 8.4 na região secundária (`dr_region`).
2. Atualize o segredo `DB_HOST` no Secret Manager e execute `helm upgrade --install projetoev k8s/helm/projetoev`.
3. Valide `/steve/actuator/health/readiness` nas 3 réplicas e a reconexão automática das estações OCPP via hash de afinidade por `chargeBoxId`.
4. Realize testes semestrais de DR registrando tempos reais de RPO/RTO.

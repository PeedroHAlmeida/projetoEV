# Roteiro de Resolução para IA — B-05: Fechar Transações Órfãs e Conciliar Paradas Tardias

**Etapa:** 1.1 (MVP) | **Escopo:** `[OCPP]` | **Prioridade:** Crítica | **Dependências:** `B-02`, `B-03`

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` e `planejamento/INTEGRACAO.txt` (seções 4.1 e 5 — `CF-03`, `CF-06`).
2. `planejamento/GRUPO_B.txt` (tarefa `B-05`) e `docs/b/energia.md` (regras da `B-02`).
3. Arquivos-alvo: `service/TransactionService.java`, `service/CentralSystemService16_Service.java`, `repository/impl/TransactionRepositoryImpl.java`, `utils/TransactionStopServiceHelper.java`.

## 2. Objetivo & Fronteiras
- **Fazer:**
  1. Job agendado que detecta e encerra transações órfãs (reboot/novo Boot da estação, conector `Available` há X minutos sem Stop, duração máxima excedida), usando o último meter value e novo `eventActor` de fechamento automático.
  2. Conciliar `StopTransaction` tardio (fila offline da estação) sem duplicar encerramento e atualizando energia/revisão.
  3. Reprocessar cálculos de energia que falharam ou ficaram desatualizados, limitar recálculos por excesso de leituras tardias e respeitar data de corte pós-`B-02`.
- **NÃO fazer:** Não implemente a cobrança aqui (fica para `C-05`).

## 3. Passo a Passo (Ordens Simples)
1. **Criar migração Flyway:** Crie `V1_2_<AAAAMMDDHHmm>__b_orphan_transactions.sql` adicionando novo valor de `event_actor` (ex.: `auto_orphan`) e índices necessários para buscar transações abertas com eficiência.
2. **Criar configuração `steve.ocpp.orphan-transactions.*`:** Parâmetros configuráveis para: habilitado, intervalo do job, tempo em `Available`, duração máxima, prazo máximo e limite de leituras tardias para recálculo, e data de corte da energia.
3. **Implementar detector e fechamento automático:**
   - Identifique transações abertas elegíveis sem lock global longo (idempotente: nunca feche a mesma transação duas vezes).
   - Encerre com o último meter value válido e marque `ClosureType.AUTO_ORPHAN`.
4. **Implementar conciliação de `StopTransaction` tardio:** Se chegar `StopTransaction` para uma transação já fechada como órfã, concilie os dados reais enviados pela estação (sem criar registro duplicado), recalcule `transaction_energy` incrementando `revision` e prepare a sinalização `LATE_STOP_CORRECTION`.
5. **Reconciliar energia pendente e limitar leituras tardias:** Crie rotina para recalcular transações encerradas pós-data de corte sem linha em `transaction_energy` ou desatualizadas, respeitando o teto de prazo e quantidade de leituras tardias.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Operação 100% idempotente sob concorrência (job + chegada simultânea de `StopTransaction` não geram duplicidade nem corrupção).
- [ ] Proteção contra DoS/sobrecarga: limite rígido de leituras tardias impede recálculo infinito em cascata.
- [ ] Dados brutos recebidos da estação nunca são apagados ou adulterados.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Limites configuráveis em `application.yml` com valores padrão seguros e documentados.
- [ ] Logs claros informando motivo do fechamento automático (`REBOOT`, `CONNECTOR_AVAILABLE`, `MAX_DURATION`) com `chargeBoxId` e `transactionPk`.

## 6. Validação & Critério de Conclusão
- Escrever testes de integração cobrindo: reboot da estação, offline prolongado, stop tardio após fechamento automático, reprocessamento de falha de energia e limite de leituras tardias.
- Garantir que nenhuma transação é fechada duas vezes e todos os testes existentes continuam verdes.

# Roteiro de Resolução para IA — C-05: Motor de Tarifação e Cálculo de Cobrança por Sessão

**Etapa:** 1.2 (MVP) | **Escopo:** `[Back]` | **Prioridade:** Crítica | **Dependências:** `C-04`, `B-06` (evento `OcppTransactionFinalized`)

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (Seção 4 — `BigDecimal`, idempotência, `Wh` inteiro e `NULL != 0`; Seção 6 — `@EventListener` + `@Async`).
2. `planejamento/INTEGRACAO.txt` (seções 4.1, 4.3 e `CF-07` — contratos `OcppTransactionFinalized`, `TariffService`, `ChargeQueryService`, tabela `charging_session_charge`).
3. `planejamento/GRUPO_C.txt` (tarefa `C-05`).

## 2. Objetivo & Fronteiras
- **Fazer:** Criar o pacote `billing/` com:
  1. Cadastro de tarifas (preço por kWh, por minuto, taxa fixa por sessão e taxa de ociosidade simples) vinculadas a local, estação ou conector, com regra de precedência clara (`conector > estação > local`).
  2. Cotação prévia (`TariffService.quote`) para o app/API.
  3. Listener `@EventListener` + `@Async` de `OcppTransactionFinalized` que calcula o valor em `BigDecimal` (BRL, regra de arredondamento `HALF_EVEN` ou `HALF_UP` documentada) e salva **snapshot imutável da tarifa** + cobrança em `charging_session_charge` (idempotente por `transactionPk + revision`, recalculando quando `revision` aumenta).
  4. Respeitar estritamente `energyWh == null` ou `needsReview == true` (não cobrar automaticamente — marcar para revisão) e política configurável para transações não autorizadas (`B-03`).
- **NÃO fazer:** **NÃO altere as tabelas core de transação** (`transaction_start`/`transaction_stop`). Não debite carteira nem chame gateway aqui (isso é da `C-06`/`C-07`).

## 3. Passo a Passo (Ordens Simples)
1. **Criar migração Flyway:** Crie `V1_2_<AAAAMMDDHHmm>__c_billing.sql` com:
   - `tariff` (id, `tenant_id`, nome, moeda `BRL`, `price_per_kwh`, `price_per_minute`, `session_fee`, `idle_fee_per_minute`, escopo/alvo: `location_id` / `charge_box_id` / `connector_id`, vigência, ativo).
   - `charging_session_charge` (`transaction_pk`, `revision`, `tariff_id`, `tariff_snapshot_json`, `energy_wh`, `duration_seconds`, `total_amount`, `currency`, `status` [`CALCULATED`, `NEEDS_REVIEW`, `WAIVED`, `SUPERSEDED`], `calculated_at`, chave única em `(transaction_pk, revision)`).
2. **Implementar resolução de tarifa e `TariffService.quote`:** Resolva a tarifa vigente pela precedência `conector > estação > local` usando `LocationService` (`C-04`).
3. **Implementar calculadora pura de cobrança:** Use exclusivamente `BigDecimal` (escala de cálculo alta, arredondamento final em 2 casas decimais documentado). Trate `stoppedAt < startedAt` (relógio errado da estação) marcando `NEEDS_REVIEW`.
4. **Implementar listener de `OcppTransactionFinalized`:**
   - Use `@EventListener` + `@Async` (NUNCA `@TransactionalEventListener`).
   - Se `energyWh == null` ou `needsReview == true`, grave registro com status `NEEDS_REVIEW` (nunca cobrar R$ 0,00 fingindo que energia é zero).
   - Se `revision` já foi processada, ignore (idempotente); se `revision` for maior, recalcule e substitua/versione a cobrança anterior.
5. **Expor `ChargeQueryService`:** Forneça consultas limpas para recibos (`D-10`) e relatórios (`D-09`).

## 4. Checklist de Segurança (Obrigatório)
- [ ] Dinheiro 100% em `BigDecimal` (zero `float`/`double`).
- [ ] Idempotência rigorosa: receber o mesmo `(transactionPk, revision)` duas vezes nunca duplica cobrança.
- [ ] Snapshot da tarifa gravado na cobrança: editar uma tarifa no futuro **nunca** altera cobranças passadas.
- [ ] Valores negativos de preço/taxa rejeitados na validação.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Cotação (`quote`) exibe claramente cada componente do preço (R$/kWh, taxa de sessão, minuto, ociosidade) para o motorista entender antes de carregar.
- [ ] Regra de arredondamento e precedência documentada em `docs/c/tarifacao.md`.

## 6. Validação & Critério de Conclusão
- Testes unitários e `*IT` cobrindo kWh, tempo, taxa fixa, ociosidade, `energyWh == null`, `needsReview == true`, transação não autorizada, duplicidade de evento e recálculo por `revision` maior.
- Comprovar em teste que alterar uma tarifa não modifica cobranças já emitidas.

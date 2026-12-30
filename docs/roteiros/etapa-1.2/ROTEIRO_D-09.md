# Roteiro de Resolução para IA — D-09: Relatórios Operacionais e Financeiros Básicos

**Etapa:** 1.2 (MVP) | **Escopo:** `[Dados]` | **Prioridade:** Alta | **Dependências:** `B-02`, `C-05`

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (Seção 3 — consultas somente leitura em `report/`, `CF-06`; Seção 4 — RBAC e proteção contra CSV Injection).
2. `planejamento/INTEGRACAO.txt` (seções 3, 4.3 `ChargeQueryService`, 4.5 `/api/v1/reports/*` e `CF-06`).
3. `planejamento/GRUPO_D.txt` (tarefa `D-09`).
4. Arquivos-alvo: novo pacote `report/`, `service/TransactionReportService.java`, `web/api/StatisticsRestController.java`, views de relatório.

## 2. Objetivo & Fronteiras
- **Fazer:** Criar o pacote `report/` com consultas **somente leitura** calculando energia entregue (kWh, a partir de `transaction_energy` da `B-02`), quantidade de sessões, receita (a partir das cobranças da `C-05`), ticket médio e taxa de utilização por estação, local e período, com exportação em **CSV e XLSX** e endpoints `/api/v1/reports/*` protegidos por papel (`ADMIN`, `OPERADOR`, `FINANCEIRO`, `SUPORTE`). Manter 100% compatível o CSV atual de `TransactionReportService`.
- **NÃO fazer:** **NÃO altere** `TransactionRepositoryImpl` nem os repositórios transacionais. Nunca faça escrita nas tabelas transacionais/comerciais.

## 3. Passo a Passo (Ordens Simples)
1. **Criar consultas somente leitura em `report/`:** Escreva queries jOOQ otimizadas (com filtros obrigatórios de período para evitar full-table scan) agregando energia (`Wh` → `kWh` sem contar `NULL` como zero), sessões, receita (`BigDecimal` BRL), ticket médio e utilização por estação/local.
2. **Expor endpoints `/api/v1/reports/*`:** Implemente filtros por `from`, `to` (ISO-8601 UTC), `locationId`, `chargeBoxId`, exigindo papel autorizado (`ADMIN`, `FINANCEIRO`, `OPERADOR` ou `SUPORTE`).
3. **Implementar exportação CSV e XLSX:**
   - Mantenha o formato do CSV legado em `TransactionReportService` intacto.
   - Adicione exportação em CSV (UTF-8 com BOM opcional para Excel pt-BR) e XLSX com cabeçalhos claros em pt-BR.
   - **Sanitize células contra CSV/Formula Injection** (prefixar com `'` valores que comecem com `=`, `+`, `-`, `@`).
4. **Adicionar visão no painel:** Inclua tela/botões simples em pt-BR para filtrar período e baixar o relatório.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Queries 100% somente leitura e parametrizadas (jOOQ).
- [ ] Intervalo máximo de consulta validado (ex.: máx. 12 meses por requisição) para evitar DoS no banco.
- [ ] Proteção contra **CSV/Excel Formula Injection** em todos os campos de texto exportados (nomes de local, estação, usuário).
- [ ] Checagem explícita de papel nos endpoints de relatório (motoristas não acessam).

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Cabeçalhos, números e moedas claros em pt-BR; datas em formato legível e consistente.
- [ ] Transações com energia `NULL` (em revisão) são contabilizadas separadamente e nunca distorcem a média como se fossem `0 kWh`.
- [ ] Geração de 1 mês de dados executa em menos de 5 segundos.

## 6. Validação & Critério de Conclusão
- Testes de integração conferindo que os totais do relatório batem exatamente com a soma das transações/cobranças de teste.
- Teste de regressão garantindo compatibilidade do CSV atual (`TransactionReportService`) e teste de performance (< 5 s para 1 mês).

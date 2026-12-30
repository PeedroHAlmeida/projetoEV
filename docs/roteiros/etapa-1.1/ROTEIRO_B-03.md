# Roteiro de Resolução para IA — B-03: Sinalizar e Tratar Transações Não Autorizadas

**Etapa:** 1.1 (MVP) | **Escopo:** `[OCPP]` | **Prioridade:** Alta | **Dependências:** `B-02` (sequência `CF-03`)

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (regras OCPP e sequência obrigatória `CF-03` em `CentralSystemService16_Service`).
2. `planejamento/INTEGRACAO.txt` (seção 4.1 — campo `authorization` de `OcppTransactionFinalized`, seção 6.3 — feature flags).
3. `planejamento/GRUPO_B.txt` (tarefa `B-03`).
4. Arquivos-alvo: `service/CentralSystemService16_Service.java`, `service/CentralSystemService16_ServiceValidator.java`, `repository/impl/OcppServerRepositoryImpl.java`.

## 2. Objetivo & Fronteiras
- **Fazer:** Persistir em 100% das novas transações o resultado real da autorização (`ACCEPTED`, `INVALID`, `BLOCKED`, `EXPIRED`, `CONCURRENT_TX`, `UNKNOWN`) retornado por `validateStart()` / `IdTagInfo`, e adicionar a flag `steve.ocpp.stop-unauthorized-transactions` (padrão `false`) para disparar `RemoteStop` quando a tag for `INVALID`/`BLOCKED`/`EXPIRED`.
- **NÃO fazer:** **NÃO mude a resposta OCPP** devolvida à estação no `StartTransactionResponse`. Não implemente regras de cobrança ou bloqueio por saldo (fica para `C-05`/`C-06`).

## 3. Passo a Passo (Ordens Simples)
1. **Criar migração Flyway:** Crie `V1_2_<AAAAMMDDHHmm>__b_transaction_authorization.sql` adicionando a persistência do status de autorização da transação (compatível com transações antigas como `UNKNOWN` ou `NULL`).
2. **Criar propriedades no prefixo `steve.ocpp.*`:** Adicione `steve.ocpp.stop-unauthorized-transactions` com valor padrão `false` (usando `@ConfigurationProperties` própria, sem editar `SteveProperties.java`).
3. **Persistir autorização no `StartTransaction`:** No `CentralSystemService16_Service` e `OcppServerRepositoryImpl`, capture o `AuthorizationStatus` devolvido pela validação e grave junto com o início da transação.
4. **Disparar `RemoteStop` opcional:** Quando a flag estiver `true` e o status for `INVALID`, `BLOCKED` ou `EXPIRED`, agende/envie `RemoteStopTransaction` de forma assíncrona após responder à estação (um erro no envio nunca pode falhar o `StartTransaction`).
5. **Escrever testes:** Cubra todos os status (`ACCEPTED`, `INVALID`, `BLOCKED`, `EXPIRED`, `CONCURRENT_TX`), além do comportamento com a flag `false` e `true`.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Transações não autorizadas ficam claramente marcadas no banco para auditoria e cobrança (evita fraude silenciosa).
- [ ] Feature flag entra `false` por padrão para não derrubar carregadores em campo inesperadamente.
- [ ] Falha ao tentar enviar `RemoteStop` é apenas logada (com `chargeBoxId` e `transactionPk`, sem PII) e não afeta o protocolo OCPP.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Resposta OCPP à estação permanece 100% compatível com a especificação OCPP 1.6.
- [ ] Status gravado usa os mesmos valores do contrato `AuthorizationOutcome` definido em `INTEGRACAO.txt`.

## 6. Validação & Critério de Conclusão
- Rodar testes unitários e de integração (`Ocpp16JsonCsmsCertificationIT` + novos testes de cada status).
- Confirmar que 100% das transações novas gravam o status de autorização corretamente.

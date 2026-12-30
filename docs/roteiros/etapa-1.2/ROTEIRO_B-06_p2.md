# Roteiro de Resolução para IA — B-06 (Parte 2): Implementar Contratos Reais de Eventos e Comandos Remotos

**Etapa:** 1.2 (MVP) | **Escopo:** `[OCPP]` | **Prioridade:** Crítica | **Dependências:** `B-02`, `B-03`, `B-05`

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (Seção 4 — idempotência e resiliência OCPP; Seção 6 — `@EventListener` + `@Async`).
2. `planejamento/INTEGRACAO.txt` (seções 4.1 e 4.2 — contratos `OcppTransactionFinalized`, `RemoteChargingCommands`, `ChargePointStatusQuery`).
3. `planejamento/GRUPO_B.txt` (tarefa `B-06`, bloco `Parte 2`).
4. Arquivos-alvo: `service/notification/OcppTransactionFinalized.java`, `service/RemoteChargingCommands.java`, `service/ChargePointStatusQuery.java`, `service/ChargePointServiceClient.java`, `service/CentralSystemService16_Service.java`.

## 2. Objetivo & Fronteiras
- **Fazer:** Implementar os beans reais de produção para os 3 contratos publicados na Parte 1:
  1. Publicação de `OcppTransactionFinalized` **após o commit**, uma vez por revisão (com coluna/controle próprio de `revision` que sobe mesmo quando muda só o `ClosureType`), incluindo republicação em correção tardia.
  2. `RemoteChargingCommands` (`startRemote`, `stopRemote`, `getResult`) com validações de `idTag`/estação/transação ativa e timeout devolvendo `ERROR` se a estação JSON não responder.
  3. `ChargePointStatusQuery` (`getStation`, `getConnectors`, `isOnline`) seguindo exatamente as regras de nulos e conector 0 de `INTEGRACAO.txt`.
  4. Definir a estratégia de conciliação de eventos perdidos em queda de servidor (antes da `C-05`).
- **NÃO fazer:** Não mude as assinaturas públicas das interfaces sem PR acordado em `INTEGRACAO.txt`.

## 3. Passo a Passo (Ordens Simples)
1. **Revisar contratos e migração de revisão:** Se necessário, crie migração `V1_2_<AAAAMMDDHHmm>__b_transaction_finalized_revision.sql` para controlar `revision` independente da revisão apenas de `transaction_energy`.
2. **Publicar `OcppTransactionFinalized` pós-commit:** Dispare o evento após a persistência confirmada no encerramento (estação, manual, órfã) e em correções por `StopTransaction`/leitura tardia. Trate exceções de listeners para nunca quebrar o fluxo OCPP.
3. **Implementar `RemoteChargingCommands`:** Envolva `ChargePointServiceClient`, replicando as validações de elegibilidade da estação, `idTag` e transação ativa (`SteveException.BadRequest` / `NotFound`), e aplique timeout configurável no `getResult(taskUuid)`.
4. **Implementar `ChargePointStatusQuery`:** Consulte sessões/heartbeat e status de conectores garantindo retorno vazio/lista vazia/`false` para estação desconhecida.
5. **Escrever testes de integração:** Prove publicação única pós-commit, incremento de `revision` em correção, timeout em estação sem resposta e `RemoteStart`/`RemoteStop` no simulador.

## 4. Checklist de Segurança (Obrigatório)
- [ ] `startRemote` valida que `idTag` está autorizada e estação está elegível antes de enviar comando.
- [ ] `stopRemote` valida que a transação existe e está ativa.
- [ ] Falha em qualquer listener do evento nunca derruba o processamento da mensagem OCPP.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] `getResult` nunca fica preso em `PENDING` eternamente (timeout retorna `ERROR` com mensagem clara).
- [ ] Contratos 100% aderentes a `INTEGRACAO.txt`, permitindo que cobrança e API substituam os stubs sem quebrar código.

## 6. Validação & Critério de Conclusão
- Testes de contrato e integração verdes (`mvnw.cmd test` + `*IT`).
- `RemoteStart` e `RemoteStop` validados via fachada contra o simulador OCPP.

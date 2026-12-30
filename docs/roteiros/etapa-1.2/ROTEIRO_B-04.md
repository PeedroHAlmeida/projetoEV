# Roteiro de Resolução para IA — B-04: Salvar Histórico de Comandos OCPP e Limpar Memória

**Etapa:** 1.2 (MVP) | **Escopo:** `[OCPP]` | **Prioridade:** Alta | **Dependências:** Nenhuma (usa usuário do Spring Security / `"sistema"` até `C-01`)

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (segurança de logs/parâmetros sem segredos).
2. `planejamento/INTEGRACAO.txt` (seção 3 — `TaskStore`, `tasks.jsp`).
3. `planejamento/GRUPO_B.txt` (tarefa `B-04`).
4. Arquivos-alvo: `repository/TaskStore.java`, `repository/impl/TaskStoreImpl.java`, `ocpp/CommunicationTask.java`, `web/controller/TaskController.java`, `src/main/webapp/WEB-INF/views/tasks.jsp`, `taskResult.jsp`.

## 2. Objetivo & Fronteiras
- **Fazer:** Persistir no banco o histórico de todo comando OCPP enviado (`taskUuid`, origem, usuário, estação, operação, parâmetros **sem segredos**, resposta/erro, horários), limitar o `TaskStore` em memória por TTL e tamanho máximo (eliminando memory leak) e atualizar a tela de tarefas para consultar o histórico persistido.
- **NÃO fazer:** Não gravar senhas, `AuthorizationKey`, certificados privados ou segredos de `ChangeConfiguration` em claro no histórico.

## 3. Passo a Passo (Ordens Simples)
1. **Criar migração Flyway:** Crie `V1_2_<AAAAMMDDHHmm>__b_command_history.sql` com tabela de histórico de comandos e índices por `task_uuid`, `charge_box_id` e `created_at`.
2. **Sanitizar parâmetros antes de persistir:** Crie um sanitizador que mascare campos sensíveis (ex.: `AuthorizationKey`, `BasicAuthPassword`, tokens/credenciais em `ChangeConfiguration` ou `DataTransfer`) substituindo por `"***"`.
3. **Persistir ciclo de vida da tarefa:** Grave o comando ao ser criado e atualize o status/resposta/erro e timestamp ao concluir (ou expirar). Registre o usuário autenticado do Spring Security (ou `"sistema"` quando automático).
4. **Adicionar TTL e limite máximo no `TaskStoreImpl`:** Configure limpeza periódica e teto máximo em memória (via `steve.ocpp.task-store.*`), mantendo tarefas ativas em memória e consultando o banco para histórico antigo.
5. **Atualizar `TaskController` e `tasks.jsp`/`taskResult.jsp`:** Exiba tarefas ativas e histórico persistido com paginação/filtros básicos.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Sanitização testada comprovando que senhas/chaves de configuração **nunca** são gravadas em claro no banco.
- [ ] Limite de memória no `TaskStore` previne OOM / DoS por volume de comandos.
- [ ] Queries 100% em jOOQ parametrizado.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Operador consegue ver quem disparou o comando, quando e qual foi a resposta da estação mesmo após reinício do servidor.
- [ ] Tela de tarefas continua rápida e fácil de filtrar por estação e período.

## 6. Validação & Critério de Conclusão
- Teste automatizado de expiração/limite do `TaskStore` e de sanitização de segredos.
- Teste confirmando que o histórico sobrevive ao restart da aplicação e que a memória permanece estável sob envio contínuo.

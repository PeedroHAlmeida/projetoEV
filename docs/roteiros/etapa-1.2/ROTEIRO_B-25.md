# Roteiro de Resolução para IA — B-25: Corrigir Desconexão de Estações em Rajada Inicial

**Etapa:** 1.2 (MVP) | **Escopo:** `[OCPP]` | **Prioridade:** Média | **Dependências:** Nenhuma

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (regra `CF-01` caso seja necessário atualizar dependência no `pom.xml`).
2. `planejamento/GRUPO_B.txt` (tarefa `B-25`).
3. Arquivos-alvo: `config/MessagingConfiguration.java`, `src/test/.../issues/Issue2107IT.java`.

## 2. Objetivo & Fronteiras
- **Fazer:** Investigar e corrigir a condição de corrida que ocorre logo após a subida do servidor quando múltiplas estações enviam mensagens simultaneamente (`MessageDispatchingException: "The application context is not ready"` no `ocppInChannel`, derrubando a conexão com código WS `1011`).
- **NÃO fazer:** Não altere `pom.xml` antes da `D-02` (prefira workaround limpo no CSMS).

## 3. Passo a Passo (Ordens Simples)
1. **Reproduzir a corrida em teste:** Analise `Issue2107IT.java` e `MessagingConfiguration.java` e crie um teste determinístico que dispare rajada concorrente de mensagens no `ocppInChannel` durante/logo após a inicialização do contexto Spring.
2. **Confirmar a causa raiz:** Verifique o comportamento de `AbstractMessageChannel.assertApplicationRunning` no Spring Integration 7.1.1 e a ordem de inicialização entre o endpoint WebSocket e os canais Spring Integration.
3. **Implementar correção limpa:**
   - Verifique se existe versão corretiva do Spring Integration ou, preferencialmente, garanta no CSMS que os canais (`ocppInChannel` e demais) estejam totalmente iniciados/prontos antes de aceitar conexões/mensagens WebSocket (ou via `SmartLifecycle` / ordem de fase).
4. **Validar estabilidade:** Execute o novo teste e `Issue2107IT` repetidas vezes (ex.: 10 execuções consecutivas) para comprovar ausência de flakiness.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Conexões que chegarem antes do servidor estar pronto recebem tratamento controlado (sem exceções não tratadas ou vazamento de recursos).
- [ ] Nenhuma alteração reduz validações de handshake ou autenticação WebSocket.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Carregadores que reconectam todos ao mesmo tempo após um restart do servidor não são derrubados com erro `1011`.
- [ ] Logs claros caso alguma conexão seja recusada durante o boot.

## 6. Validação & Critério de Conclusão
- Teste que reproduz a condição de corrida falha antes da correção e passa consistentemente depois.
- `Issue2107IT` estável em execuções repetidas.

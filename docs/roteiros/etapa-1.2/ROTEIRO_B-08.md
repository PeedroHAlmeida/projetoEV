# Roteiro de Resolução para IA — B-08: Endurecer Segurança OCPP (Bloquear SOAP/1.2/1.5 por Padrão)

**Etapa:** 1.2 (MVP) | **Escopo:** `[OCPP]` | **Prioridade:** Crítica | **Dependências:** `B-09`

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (Seção 4 — negação por padrão, rate limit, feature flags).
2. `planejamento/INTEGRACAO.txt` (seção 3 — ajustar `SecurityProfileValidator.java` e bloco `steve.ocpp.*` do `application.yml`).
3. `planejamento/GRUPO_B.txt` (tarefa `B-08`).
4. Arquivos-alvo: `config/OcppConfiguration.java`, `ocpp/soap/MessageHeaderInterceptor.java`, `ocpp/ws/OcppWebSocketHandshakeHandler.java`, `web/validation/SecurityProfileValidator.java`, bloco `steve.ocpp.*` do `application.yml`.

## 2. Objetivo & Fronteiras
- **Fazer:** Tornar a configuração padrão de produção segura: desligar SOAP e OCPP 1.2/1.5 por padrão em `prod` (habilitável explicitamente se necessário), exigir perfil de segurança `>= 1` para estações novas, adicionar IP allowlist por estação para SOAP legado, aplicar limite de tentativas (rate limit) de handshake por IP/`chargeBoxId`, manter auto-registro desligado e documentar a migração de estações existentes.
- **NÃO fazer:** Não quebre estações já existentes em produção (a regra de perfil `>= 1` vale para o padrão de instalações/cadastros novos, com opção documentada de migração).

## 3. Passo a Passo (Ordens Simples)
1. **Endurecer protocolos padrão em `prod`:** Configure `steve.ocpp.enabled-protocols` em produção para habilitar apenas `OCPP 1.6 JSON` por padrão (mantendo SOAP e 1.2/1.5 opt-in explícito).
2. **Exigir perfil >= 1 em novas estações:** Atualize validação (`SecurityProfileValidator`) com flag configurável para recusar Perfil 0 em cadastros novos em produção.
3. **Proteger SOAP legado (`MessageHeaderInterceptor`):** Adicione suporte a allowlist de IP por estação quando SOAP estiver explicitamente habilitado, rejeitando requisições de IPs não autorizados.
4. **Rate limit no handshake WebSocket (`OcppWebSocketHandshakeHandler`):** Limite tentativas falhas de handshake por IP e por `chargeBoxId` (retornando HTTP `429` ou fechando conexão após excesso), protegendo contra brute force de senha Basic Auth.
5. **Documentar guia de migração:** Escreva em `docs/b/seguranca-ocpp.md` como migrar estações legadas (Perfil 0 ou SOAP) sem indisponibilidade.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Mensagem SOAP ou WS forjada com `chargeBoxId` válido é rejeitada na configuração padrão de produção.
- [ ] Auto-registro de estações desconhecidas permanece `false` por padrão.
- [ ] Brute force de handshake WebSocket é bloqueado pelo rate limit.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Mensagem de validação no cadastro de estação explica claramente em pt-BR por que Perfil 0 não é aceito em produção.
- [ ] Testes existentes de certificação e perfis continuam verdes no perfil `test`/`dev`.

## 6. Validação & Critério de Conclusão
- Teste automatizado prova rejeição de mensagem SOAP/WS forjada na configuração padrão.
- Testes de rate limit de handshake e IP allowlist SOAP passando, junto com toda a suíte OCPP existente.

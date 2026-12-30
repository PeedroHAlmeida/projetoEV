# Roteiro de Resolução para IA — B-09: Validar TLS/WSS e mTLS dos Carregadores Atrás do Proxy

**Etapa:** 1.2 (MVP) | **Escopo:** `[OCPP]` | **Prioridade:** Crítica | **Dependências:** `D-05` (proxy em homologação)

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (Seção 4 — transporte seguro e validação de proxy).
2. `planejamento/INTEGRACAO.txt` (seção 3 — bloco `steve.ocpp.security` no `application.yml`).
3. `planejamento/GRUPO_B.txt` (tarefa `B-09`).
4. Arquivos-alvo: `ocpp/ws/OcppWebSocketHandshakeHandler.java`, `service/CertificateValidator.java`, bloco `steve.ocpp.security` do `application.yml`.

## 2. Objetivo & Fronteiras
- **Fazer:** Validar e corrigir o tratamento de TLS terminado no proxy reverso na camada Java: leitura segura de `protocol-header-from-proxy` e `client-cert-header-from-proxy` (OCPP Security Profile 3 / mTLS), exigência rígida de canal seguro no Perfil 2 (recusar WS sem TLS) e validação completa do certificado cliente no `CertificateValidator` (cadeia, validade, CN/SAN batendo com `chargeBoxId`).
- **NÃO fazer:** Não altere configurações de Nginx/Ingress/Let's Encrypt (já coberto na `D-05`).

## 3. Passo a Passo (Ordens Simples)
1. **Revisar handshake com proxy:** Inspecione `OcppWebSocketHandshakeHandler` para verificar como `protocol-header-from-proxy` e `client-cert-header-from-proxy` são parseados (incluindo URL-encoding/PEM enviado por Nginx ou Traefik).
2. **Garantir recusa no Perfil 2 sem TLS:** Assegure que uma estação configurada no Perfil 2 seja rejeitada (`400`/`403`) se o canal não for seguro (`wss://` direto ou `https` via proxy confiável).
3. **Validar mTLS no Perfil 3 (`CertificateValidator`):** Teste parsing de certificado vindo no header do proxy, verificação de validade temporal, assinatura contra a CA configurada e correspondência do identificador da estação.
4. **Configurar bloco `steve.ocpp.security`:** Documente e ajuste as propriedades padrão para homologação/produção atrás de proxy.
5. **Escrever testes de integração:** Cubra Perfil 2 com/sem TLS, Perfil 3 com certificado válido, expirado, forjado e CN divergente.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Conexão Perfil 2 sem TLS é recusada em 100% dos casos.
- [ ] Certificado cliente expirado, revogado ou de outra estação é rejeitado no Perfil 3.
- [ ] Headers de proxy só são aceitos quando explicitamente habilitados por configuração (nunca confiar cegamente em ambiente exposto diretamente).

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Mensagens de log no handshake indicam claramente o motivo da recusa (ex.: `TLS required for profile 2`, `Certificate CN mismatch`) sem logar chaves privadas ou senhas.
- [ ] Guia curto em `docs/b/` explicando os headers esperados do proxy.

## 6. Validação & Critério de Conclusão
- Testes automatizados de Perfil 2 e Perfil 3 (com e sem proxy simulado) passando.
- Estações Perfil 2 (WSS + Basic) e Perfil 3 (mTLS) conectando na bancada atrás do proxy da `D-05`.

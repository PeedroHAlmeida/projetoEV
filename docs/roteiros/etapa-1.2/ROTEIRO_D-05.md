# Roteiro de Resolução para IA — D-05: Proxy Reverso com HTTPS e WebSocket Seguro

**Etapa:** 1.2 (MVP) | **Escopo:** `[Infra]` | **Prioridade:** Crítica | **Dependências:** `D-02`

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (Seção 4 — transporte seguro HTTPS/WSS/mTLS).
2. `planejamento/INTEGRACAO.txt` (dependência `B-09 <- D-05`).
3. `planejamento/GRUPO_D.txt` (tarefa `D-05`).
4. Arquivos-alvo: `infra/`, `docker-compose.yml`, `k8s/`.

## 2. Objetivo & Fronteiras
- **Fazer:** Configurar proxy reverso (Nginx ou Traefik) no `docker-compose.yml` e Ingress no Kubernetes com TLS automático, redirecionamento HTTP → HTTPS para painel/API, suporte estável a WebSocket (WSS com timeouts compatíveis com o ping OCPP) e repasse seguro dos cabeçalhos de protocolo (`X-Forwarded-Proto`) e de certificado cliente (para mTLS da `B-09`).
- **NÃO fazer:** Não altere o código Java de validação de certificado do handshake OCPP (fica para `B-09`).

## 3. Passo a Passo (Ordens Simples)
1. **Escolher e configurar o proxy em `infra/proxy/`:** Configure Nginx (ou Traefik) com TLS 1.2/1.3 forte (cifras modernas, sem TLS 1.0/1.1) e certificados automáticos (Let's Encrypt/cert-manager em homologação e autoassinado para dev local).
2. **Habilitar WebSocket OCPP (`/steve/websocket/**`):** Configure `Upgrade` e `Connection "upgrade"`, timeouts altos (`proxy_read_timeout` / `proxy_send_timeout` maiores que o intervalo de ping OCPP) e desative buffering que derrube conexões longas.
3. **Encaminhar cabeçalhos confiáveis para a aplicação:** Repasse `X-Forwarded-For`, `X-Forwarded-Proto` e o header do certificado cliente (`X-Client-Cert` ou equivalente esperado pela aplicação na `B-09`), **sobrescrevendo/descartando** qualquer header forjado vindo de fora.
4. **Forçar HTTPS no painel e API:** Configure redirecionamento `301` de HTTP → HTTPS para `/steve/manager/**` e `/steve/api/**`, mantendo flexibilidade controlada apenas para carregadores perfil 0/1 em rede isolada se necessário.
5. **Integrar no `docker-compose.yml` e `k8s/`:** Adicione o serviço de proxy ao compose e o manifest de `Ingress` em `k8s/` com anotações equivalentes.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Apenas TLS 1.2+ habilitado, com ciphers fortes (meta: nota A no SSL Labs).
- [ ] Headers de proxy (`X-Forwarded-Proto`, certificado cliente) são **sempre** substituídos pelo proxy — cliente externo não pode forjá-los.
- [ ] Porta direta do SteVe (8180) não fica exposta publicamente na internet, apenas na rede interna atrás do proxy.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Acesso via `http://` redireciona automaticamente para `https://` sem erro confuso.
- [ ] Instruções simples em `docs/` para subir com HTTPS local/homologação.

## 6. Validação & Critério de Conclusão
- Painel e API acessíveis somente por HTTPS em homologação (nota A no SSL Labs).
- Conexão WSS simulada permanece estável por 24 h sem quedas por timeout do proxy.

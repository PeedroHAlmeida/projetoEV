# Roteiro de Resolução para IA — C-03: Hardening Web/API (Rate Limit, Bloqueio e Headers)

**Etapa:** 1.2 (MVP) | **Escopo:** `[Segurança]` | **Prioridade:** Alta | **Dependências:** `C-01`, `D-01`

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (Seção 4 — OWASP ASVS, defaults seguros, fail-fast; `CF-04`).
2. `planejamento/INTEGRACAO.txt` (seção 3 — `SecurityConfiguration`, `WebUserService`).
3. `planejamento/GRUPO_C.txt` (tarefa `C-03`).
4. Arquivos-alvo: `config/SecurityConfiguration.java`, `service/WebUserService.java`, pacote `identity/`.

## 2. Objetivo & Fronteiras
- **Fazer:** Aplicar endurecimento completo na camada web e API: rate limit por IP/usuário no login (painel e motorista) e na API, bloqueio temporário após N falhas consecutivas de login, política de senha forte, cabeçalhos de segurança (`CSP`, `HSTS`, `X-Frame-Options`, `Referrer-Policy`), cookies `Secure; HttpOnly; SameSite`, timeout de sessão, limite seguro de tamanho de upload e **recusa obrigatória na subida em `prod`** se o admin inicial usar senha padrão (`1234`) ou fraca.
- **NÃO fazer:** Não mexa em arquivos de infra/Docker/`.env` (isso é da `D-01`). Ajuste o limite de upload diretamente em `application.yml` se necessário.

## 3. Passo a Passo (Ordens Simples)
1. **Recusar senha padrão/fraca em `prod` (`WebUserService.afterStart`):** Valide na inicialização que, no perfil `prod`, o admin inicial não pode ser criado com senha padrão (`1234`, `admin`, `changeme`) nem abaixo da política mínima (ex.: >= 12 caracteres). Se violar, lance exceção e aborte a subida (*fail-fast*).
2. **Criar validador de política de senha (`identity/`):** Reaproveite a mesma regra de força de senha para operadores (`C-01`) e motoristas (`C-02`).
3. **Implementar Rate Limit e Lockout:**
   - Adicione filtro de rate limiting por IP/usuário nas rotas de login (`/steve/manager/signin`, `/api/v1/auth/**`) e `/api/**`, retornando `429 Too Many Requests` com header `Retry-After`.
   - Bloqueie temporariamente a conta após N tentativas falhas consecutivas (ex.: 5 falhas → bloqueio progressivo/15 min), resetando ao autenticar com sucesso.
4. **Configurar headers e cookies em `SecurityConfiguration`:**
   - Ative `Content-Security-Policy` (compatível com JSP/Swagger), `Strict-Transport-Security` (HSTS), `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff` e `Referrer-Policy: strict-origin-when-cross-origin`.
   - Configure cookies de sessão como `HttpOnly`, `SameSite=Lax` (e `Secure` em HTTPS) e timeout de sessão configurável (ex.: 30 min).

## 4. Checklist de Segurança (Obrigatório)
- [ ] App **não sobe** em perfil `prod` com `admin/1234` (comprovado por teste).
- [ ] Teste comprova bloqueio temporário após N tentativas inválidas e retorno `429` em excesso de requisições.
- [ ] Headers OWASP presentes em respostas do painel e da API.
- [ ] Cookies de sessão com flags `HttpOnly`, `SameSite` e `Secure` (em HTTPS).

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Mensagem de bloqueio temporário e de política de senha em pt-BR claro (explicando exatamente o que ajustar ou quanto tempo aguardar).
- [ ] CSP não quebra o funcionamento do painel JSP nem do Swagger UI em dev/homologação.

## 6. Validação & Critério de Conclusão
- Testes automatizados de fail-fast em `prod`, bloqueio por tentativas, rate limit e presença dos headers de segurança.
- Scan OWASP ZAP baseline em homologação sem achados altos ou críticos.

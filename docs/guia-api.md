# Guia da API REST v1 — Projeto EV

Base URL padrão: `/steve/api/v1`

## 1. Convenções Gerais
- **Formato:** JSON em `camelCase`.
- **Datas:** ISO-8601 em UTC (`2026-12-30T20:00:00Z`).
- **Dinheiro:** `{"amount": "12.34", "currency": "BRL"}`.
- **Paginação:** `?page=0&size=50&sort=campo,asc` → `{"items": [], "page": 0, "size": 50, "total": 123}`.
- **Erros:** RFC 7807 (`application/problem+json`) em português claro (`pt-BR`).

## 2. Autenticação
- **Operadores / Integrações:** HTTP Basic (`web_user` + `api_password` BCrypt) com papéis RBAC explícitos.
- **Motoristas:** Bearer JWT (`Authorization: Bearer <accessToken>`) emitido em `/api/v1/auth/login`, restrito exclusivamente ao papel `MOTORISTA` em `/api/v1/me/**`.
- **Webhooks de Pagamento:** Validação HMAC-SHA256 via header `X-Webhook-Signature`.

## 3. Principais Endpoints

### Autenticação de Motoristas (`C-02`)
- `POST /api/v1/auth/register` — Cadastro com senha forte (mín. 12 caracteres).
- `POST /api/v1/auth/verify-email` — Confirmação de e-mail por token.
- `POST /api/v1/auth/login` — Retorna `accessToken` (15 min) + `refreshToken`.
- `POST /api/v1/auth/refresh` — Rotaciona o refresh token e revoga o anterior.
- `POST /api/v1/auth/logout` — Revoga o refresh token imediatamente.
- `POST /api/v1/auth/forgot-password` / `POST /api/v1/auth/reset-password` — Recuperação de senha sem enumeração de e-mails.

### Autoatendimento do Motorista (`C-06`, `C-07`, `C-08`, `D-10` — papel `MOTORISTA`)
- `GET /api/v1/me/wallet` — Saldo e últimas movimentações da carteira.
- `POST /api/v1/me/wallet/topups` — Cria recarga via `PIX` ou `CARD` (tokenizado `tok_...`).
- `GET /api/v1/me/sessions/current` — Consulta recarga ativa do motorista.
- `POST /api/v1/me/sessions/start` — Inicia recarga remota (valida saldo mínimo).
- `POST /api/v1/me/sessions/{transactionId}/stop` — Encerra recarga remota.
- `GET /api/v1/me/receipts/{transactionPk}` e `/pdf` — Recibo JSON ou PDF 1.4.
- `GET /api/v1/me/statement?month=YYYY-MM` — Extrato mensal da carteira.
- `POST /api/v1/me/privacy/consent` / `GET /privacy/export` / `DELETE /privacy/account` — Direitos LGPD.

### Operação & Webhooks
- `GET/POST /api/v1/locations` — Gestão de locais de recarga (`ADMIN`/`OPERADOR`).
- `GET/POST /api/v1/webUsers` — Gestão de operadores (`ADMIN`).
- `GET /api/v1/reports/*` — Relatórios operacionais e financeiros.
- `POST /api/v1/payments/webhooks/{gateway}` — Recebimento idempotente de eventos do gateway.

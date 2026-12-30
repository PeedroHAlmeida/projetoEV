# Configuração de Carregadores OCPP 1.6J — Projeto EV

## 1. Endpoint WebSocket (OCPP 1.6J)
- **Homologação / Produção (TLS obrigatório — Perfil 2/3):**
  `wss://<dominio>/steve/websocket/CentralSystemService/<chargeBoxId>`
- **Bancada Local (Perfil 0/1):**
  `ws://<ip-local>:8180/steve/websocket/CentralSystemService/<chargeBoxId>`

## 2. Perfis de Segurança OCPP (`B-08` / `B-09`)
- **Perfil 0:** Apenas bancada/testes locais (bloqueado para novas estações em produção).
- **Perfil 1:** Basic Auth (`chargeBoxId` + senha forte por estação).
- **Perfil 2 (Recomendado):** WSS (TLS 1.2+) + Basic Auth. O proxy reverso encaminha `X-Forwarded-Proto: https`.
- **Perfil 3 (mTLS):** WSS + Certificado cliente X.509 com `CN=<chargeBoxId>` encaminhado via header configurado em `steve.ocpp.security.client-cert-header-from-proxy`.

## 3. Roteiro de Validação em Bancada (`B-01` / `B-11`)
1. `BootNotification` → resposta `Accepted` + intervalo de `Heartbeat`.
2. `StatusNotification` → conector `Available`.
3. `Authorize` → `Accepted` (ou `Blocked` se carteira sem saldo com `credit-check-enabled=true`).
4. `StartTransaction` → `MeterValues` periódicos → `StopTransaction`.
5. Conferir persistência de energia (`transaction_energy`), cobrança (`charging_session_charge`) e recibo PDF (`D-10`).
6. Validar `RemoteStartTransaction`, `RemoteStopTransaction` e fechamento de transação órfã (`B-05`).

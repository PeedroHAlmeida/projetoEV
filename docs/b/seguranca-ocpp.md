# Guia de Segurança OCPP e Migração de Estações Legadas (B-08 / B-09)

## 1. Padrão Seguro de Produção
- **Protocolo padrão:** somente **OCPP 1.6 JSON (WebSocket)** habilitado em produção (`SOAP` e `OCPP 1.2/1.5` desligados por padrão, habilitados apenas via opt-in explícito).
- **Auto-registro:** permanece `false` (`auto.register.unknown.stations = false`).
- **Perfil mínimo para novas estações:** Perfil `>= 1` (Basic Auth) em rede isolada, recomendando-se **Perfil 2 (WSS + Basic Auth)** ou **Perfil 3 (mTLS)** em produção atrás do proxy reverso (`D-05`).
- **Proteção contra força bruta:** handshakes WebSocket limitados por `(IP, chargeBoxId)` via `OcppSecurityHardeningService`.

## 2. Headers Esperados do Proxy Reverso (`B-09` + `D-05`)
- `X-Forwarded-Proto: https` (obrigatório para Perfil 2 quando TLS termina no Nginx/Ingress).
- `X-Client-Cert`: certificado cliente PEM (URL-encoded) encaminhado pelo Nginx para Perfil 3, com `CN` igual ao `chargeBoxId`.
- O proxy **sempre sobrescreve** esses headers para evitar spoofing externo.

## 3. Migração sem Indisponibilidade de Estações Legadas (Perfil 0 ou SOAP)
1. Cadastre o IP fixo da estação SOAP na allowlist (`isSoapIpAllowed`) antes de habilitar SOAP legado temporariamente.
2. Para migrar uma estação Perfil 0 → Perfil 2:
   - Gere uma senha forte (`>= 16` caracteres) e configure `AuthorizationKey` via `ChangeConfiguration`.
   - Atualize o `security_profile` da estação para `2` e aponte a URL da estação para `wss://<dominio>/steve/websocket/CentralSystemService/<chargeBoxId>`.
   - Valide reconexão e `BootNotification` antes de desativar o endpoint inseguro.

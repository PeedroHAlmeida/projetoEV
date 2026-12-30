# Projeto EV — Documentação do MVP (CSMS Comercial)

Este fork comercial evolui o CSMS open-source **SteVe** (`3.15.0-SNAPSHOT`, Java 25, Spring Boot 4.1.1, MySQL 8.4) para operação comercial completa de recarga de veículos elétricos (EV).

## Índice de Documentação (D-11)
- [Manual do Operador (pt-BR)](./manual-operador.md) — Perfis RBAC, painel comercial `/manager/commercial`, locais, tarifas, carteiras, relatórios e LGPD.
- [Guia da API REST v1](./guia-api.md) — Convenções JSON/RFC 7807, autenticação Basic (operadores) e Bearer JWT (motoristas), endpoints `/api/v1/**` e webhooks HMAC.
- [Runbook Operacional do MVP](./runbook-mvp.md) — Instalação local/Docker, variáveis de ambiente, observabilidade Actuator/Prometheus, rotação de segredos e backup.
- [Configuração de Carregadores OCPP 1.6J](./configuracao-carregadores.md) — Endpoints WS/WSS, Perfis de Segurança 0–3, proxy reverso mTLS e roteiro de bancada.
- [Segurança OCPP e Migração de Legado](./b/seguranca-ocpp.md) — Hardening OCPP, allowlist SOAP e rate limiting.
- [Configuração de Ambiente e Segredos](./configuracao-ambiente.md) — Referência de variáveis `.env`.
- [Runbook de Backup e Restauração MySQL 8.4](./runbook-backup.md) — Dump/PITR, RPO ≤ 15 min e RTO ≤ 1 h.

## App do Motorista (PWA — D-08)
- Disponível em `frontend-driver/` (`index.html`, `manifest.webmanifest`, `sw.js`, `styles.css`, `app.js`).
- Instalável como PWA, responsivo, acessível (WCAG 2.1 AA) e 100% em `pt-BR`.

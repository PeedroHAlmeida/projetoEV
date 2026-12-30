# Portal do Desenvolvedor & SDKs — Projeto EV (D-22)

Integre parceiros externos, apps e sistemas ERP à API REST v1 do Projeto EV em minutos usando nossos SDKs oficiais.

## Ambiente Sandbox
- **Base URL:** `https://sandbox.projetoev.com.br/steve/api/v1`
- **Autenticação Parceiro:** HTTP Basic com papel `INTEGRACAO` ou Bearer JWT (`MOTORISTA`).
- **Webhooks:** Verificação obrigatória `HMAC-SHA256` no header `X-Webhook-Signature`.

## SDKs Disponíveis
- **JavaScript / Node.js:** `docs/portal-desenvolvedor/sdk-js/projetoev-sdk.js`
- **Python 3:** `docs/portal-desenvolvedor/sdk-python/projetoev_sdk.py`

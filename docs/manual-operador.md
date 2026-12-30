# Manual do Operador — Projeto EV (CSMS MVP)

## 1. Perfis de Acesso (RBAC)

| Papel | Painel / API de Dados | Comandos OCPP | Financeiro | Gestão de Operadores |
| :--- | :---: | :---: | :---: | :---: |
| `ADMIN` | Leitura e escrita | Sim | Sim | Sim |
| `OPERADOR` | Leitura e escrita | Sim | Leitura | Não |
| `FINANCEIRO` | Leitura | Não | Sim | Não |
| `SUPORTE` | Leitura | Não | Leitura | Não |
| `INTEGRACAO` | Conforme escopo | Conforme escopo | Não | Não |
| `MOTORISTA` | Apenas `/api/v1/me/**` | Apenas sua sessão | Apenas sua carteira | Não |

## 2. Operação Diária no Painel (`/manager`)

1. **Painel Comercial (`/manager/commercial`):** Visão consolidada de locais cadastrados, tarifas ativas, motoristas, carteiras pré-pagas, cobranças e conciliação diária de pagamentos Pix/Cartão.
2. **Locais e Estações (`/api/v1/locations` e `/manager/chargepoints`):** Cadastre o local (endereço, cidade/UF, tipo de acesso e potência máxima contratada em kW) e associe cada `chargeBoxId` via `charge_box_location`.
3. **Tarifação (`C-05`):** Tarifas configuradas por kWh, minuto, taxa fixa por sessão e ociosidade (valores sempre em `BigDecimal` / `BRL`). Alterações de tarifa **não** modificam cobranças já consolidadas (snapshot imutável).
4. **Carteiras e Pagamentos (`C-06` / `C-07`):**
   - Motoristas recarregam via Pix ou cartão tokenizado (`tok_...`).
   - O bloqueio automático por falta de saldo é controlado pela feature flag `BILLING_CREDIT_CHECK_ENABLED` (desligada por padrão).
5. **Relatórios e Recibos (`D-09` / `D-10`):**
   - Relatórios operacionais e financeiros disponíveis em `/api/v1/reports/*` (consultas somente leitura).
   - Recibos em PDF 1.4 e extrato mensal disponíveis em `/api/v1/me/receipts/{transactionPk}/pdf` e `/api/v1/me/statement`.

## 3. Privacidade e LGPD (`C-08`)

- O titular pode exportar seus dados (`GET /api/v1/me/privacy/export`) ou solicitar anonimização (`DELETE /api/v1/me/privacy/account`).
- A anonimização revoga todos os tokens ativos, remove PII (e-mail, nome, telefone) e preserva o ledger financeiro/fiscal exigido por lei.

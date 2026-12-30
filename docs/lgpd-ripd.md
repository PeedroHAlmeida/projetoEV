# Relatório de Impacto à Proteção de Dados Pessoais (RIPD) — Projeto EV (C-16)

## 1. Controlador e Encarregado (DPO)
- **Controlador:** Operador do CSMS Projeto EV (por tenant).
- **Canal do Encarregado (DPO):** `dpo@projetoev.com.br`
- **Portal do Titular:** Endpoints `/api/v1/me/privacy/consent`, `/api/v1/me/privacy/export` e `DELETE /api/v1/me/privacy/account`.

## 2. Tabela de Retenção e Bases Legais

| Categoria de Dado | Prazo de Retenção | Base Legal (LGPD) |
| :--- | :--- | :--- |
| Lançamentos financeiros, pagamentos e NFS-e/NF-e | 5 anos | Cumprimento de obrigação legal/regulatória (CTN Art. 173) |
| Telemetria de recarga (`connector_meter_value`, status) | 1 ano | Execução de contrato (Art. 7º, V) |
| Logs de acesso e trilha de auditoria (`audit_log`) | 6 meses | Marco Civil da Internet (Art. 15) / Exercício regular de direitos |
| Preferências de comunicação / consentimento | Até revogação (máx. 2 anos sem atividade) | Consentimento do titular (Art. 7º, I) |

## 3. Medidas Técnicas de Mitigação
- Senhas com hash `BCrypt`; tokens de refresh/reset armazenados exclusivamente em hash `SHA-256`.
- Zero PII (e-mail, telefone, CPF) em claro nos logs da aplicação.
- Isolamento multi-tenant (`TenantContext`) e trilha de auditoria imutável (`audit_log`).
- Anonimização sob demanda preservando a integridade contábil e fiscal do ledger.

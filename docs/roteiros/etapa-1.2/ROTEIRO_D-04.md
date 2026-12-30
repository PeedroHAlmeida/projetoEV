# Roteiro de Resolução para IA — D-04: Backup Automático e Restauração do Banco

**Etapa:** 1.2 (MVP) | **Escopo:** `[Infra]` | **Prioridade:** Crítica | **Dependências:** `D-02`

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (segurança de credenciais e privilégio mínimo).
2. `planejamento/GRUPO_D.txt` (tarefa `D-04`).
3. Arquivos-alvo: `infra/`, `docker-compose.yml`, `docs/`.

## 2. Objetivo & Fronteiras
- **Fazer:** Configurar rotina automatizada de backup do banco MariaDB/MySQL (dump lógico + binlog para Point-in-Time Recovery / PITR), política de retenção, script/runbook de restauração testado, usuário de banco da aplicação com privilégio mínimo e timezone UTC garantido.
- **NÃO fazer:** Não armazenar backups sem criptografia nem credenciais hardcoded em scripts versionados.

## 3. Passo a Passo (Ordens Simples)
1. **Garantir UTC e binlog no banco:** Configure o MariaDB/MySQL com `default-time-zone='+00:00'` e binary logging habilitado (`log-bin`, `binlog_format=ROW`) para suportar PITR com RPO <= 15 min.
2. **Criar usuário com privilégio mínimo:** Separe o usuário da aplicação (apenas `SELECT, INSERT, UPDATE, DELETE` nas tabelas do schema `stevedb`, sem `DROP`/`SUPER`) do usuário de migração/backup.
3. **Criar scripts de backup e retenção em `infra/backup/`:** Automatize dump consistente (`--single-transaction --routines --triggers`), arquivamento incremental de binlogs, criptografia em repouso e rotação/retenção (diário/semanal/mensal).
4. **Criar script e runbook de restauração (`docs/runbook-backup.md`):** Passo a passo simples em pt-BR para restaurar um dump + aplicar binlogs até um instante exato, com validação pós-restore.
5. **Executar teste real de restauração:** Crie dados de teste, rode o backup, restaure em um banco limpo e valide integridade e tempo total (RTO <= 1 h).

## 4. Checklist de Segurança (Obrigatório)
- [ ] Credenciais de backup lidas de variáveis de ambiente / arquivo `.my.cnf` montado via Secret (nunca na linha de comando `ps aux` nem no Git).
- [ ] Backups criptografados antes de envio para armazenamento externo.
- [ ] Usuário de banco da aplicação sem permissões administrativas (`SUPER`, `FILE`, `GRANT`).

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Runbook em pt-BR direto ao ponto: qualquer pessoa do time consegue restaurar o banco sob pressão seguindo o guia.
- [ ] Alertas/logs claros se o job de backup falhar.

## 6. Validação & Critério de Conclusão
- Restauração completa testada do zero e documentada.
- Evidência de atendimento a RPO <= 15 min e RTO <= 1 h.

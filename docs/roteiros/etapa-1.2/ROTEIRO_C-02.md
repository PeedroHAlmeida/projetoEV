# Roteiro de Resolução para IA — C-02: Cadastro, Login e Autenticação de Motoristas

**Etapa:** 1.2 (MVP) | **Escopo:** `[Segurança]` | **Prioridade:** Crítica | **Dependências:** `C-01`

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (Seção 4 — senhas BCrypt, zero PII nos logs, tokens revogáveis; `CF-04`).
2. `planejamento/INTEGRACAO.txt` (seções 4.3, 4.4 e 4.6 — `/api/v1/auth/**`, `/api/v1/me/**`, `MailService`, papel `MOTORISTA`).
3. `planejamento/GRUPO_C.txt` (tarefa `C-02`).
4. Arquivos-alvo: pacotes `identity/` (incl. `identity/web/`) e `customer/`, `config/SecurityConfiguration.java`, `service/UserService.java`.

## 2. Objetivo & Fronteiras
- **Fazer:** Criar autenticação de clientes finais (motoristas) totalmente separada dos operadores (`web_user`): cadastro com verificação de e-mail, login com JWT de curta duração + refresh token rotativo e revogável, recuperação de senha, logout, cadeia de segurança dedicada em `SecurityConfiguration` para `/api/v1/auth/**` e `/api/v1/me/**`, e vínculo automático da conta com o usuário OCPP (`user`) e suas tags. Usar o `MailService` existente para envio de e-mails.
- **NÃO fazer:** Não dê ao motorista qualquer acesso a `/manager/**` ou endpoints administrativos. Não crie telas do app (fica para `D-08`).

## 3. Passo a Passo (Ordens Simples)
1. **Criar migração Flyway:** Crie `V1_2_<AAAAMMDDHHmm>__c_driver_identity.sql` com tabela de credenciais de motorista (`customer_account` ligada a `user`, `email` UNIQUE, `password_hash`, `email_verified`, `active`, `tenant_id`) e tabela de tokens (`refresh_token` armazenado como hash + expiração + revogação; `verification_token` com expiração curta).
2. **Implementar endpoints em `identity/web/` (`/api/v1/auth/**`):**
   - `POST /register` (valida e-mail/senha forte, cria conta + `user`, envia e-mail de verificação em pt-BR via `MailService`).
   - `POST /verify-email`
   - `POST /login` (retorna `accessToken` JWT curto ex.: 15 min + `refreshToken`).
   - `POST /refresh` (rotaciona o refresh token e revoga o anterior).
   - `POST /logout` (revoga refresh token) e `POST /forgot-password` + `POST /reset-password`.
3. **Configurar cadeia de segurança dedicada (`SecurityConfiguration`):**
   - Cadeia stateless (Bearer JWT) para `/api/v1/me/**` exigindo papel `MOTORISTA`.
   - Garanta isolamento total: JWT de motorista recebe `403` em `/manager/**`, `/api/v1/operations/**` e rotas de operador.
4. **Chave JWT externalizada:** Leia segredo/par de chaves JWT exclusivamente de variável de ambiente (`steve.identity.jwt.*`), falhando na subida em `prod` se ausente ou fraca.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Senhas sempre em `BCrypt`; refresh tokens e tokens de reset armazenados **apenas em hash** no banco.
- [ ] Respostas de `/login` e `/forgot-password` não permitem enumeração de e-mails cadastrados (mensagem genérica).
- [ ] Motorista jamais acessa `/manager/**` ou endpoints de operador (comprovado por teste).
- [ ] Tokens expiram e podem ser revogados imediatamente no logout/troca de senha.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] E-mails de verificação e recuperação escritos em pt-BR claro, amigável e com tempo de expiração informado.
- [ ] Respostas de erro da API seguem RFC 7807 (`application/problem+json`) com mensagens claras em pt-BR.

## 6. Validação & Critério de Conclusão
- Testes de integração cobrindo: cadastro → verificação → login → refresh → logout → reset de senha.
- Testes comprovando que token expirado/revogado falha (`401`) e que motorista recebe `403` em rotas de operador/painel.

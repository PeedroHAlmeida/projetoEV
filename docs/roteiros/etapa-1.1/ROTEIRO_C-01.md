# Roteiro de Resolução para IA — C-01: Papéis de Acesso (RBAC) e Gestão de Operadores

**Etapa:** 1.1 (MVP) | **Escopo:** `[Segurança]` | **Prioridade:** Crítica | **Dependências:** Nenhuma

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (Seção 4 — Regras de Segurança e `CF-04`).
2. `planejamento/INTEGRACAO.txt` (seções 4.3 e 4.6 — Matriz de papéis e contratos `Roles`, `CurrentUser`, `WebUserAdminService`).
3. `planejamento/GRUPO_C.txt` (tarefa `C-01`).
4. Arquivos-alvo: `config/SecurityConfiguration.java`, `config/ApiAuthenticationManager.java`, `service/WebUserService.java`, `repository/impl/WebUserRepositoryImpl.java`.

## 2. Objetivo & Fronteiras
- **Fazer:** Criar RBAC completo (`ADMIN`, `OPERADOR`, `FINANCEIRO`, `SUPORTE`, `INTEGRACAO`), habilitar `@EnableMethodSecurity`, proteger rotas `/manager/**` e `/api/**` (exigindo `OPERADOR`/`ADMIN` em `/api/v1/operations/**`), criar `identity/Roles`, `CurrentUser` e `WebUserAdminService`, e corrigir o bug de `WebUserService.changePassword` que grava senha sem hash.
- **NÃO fazer:** Não criar telas JSP/HTML de gestão de operadores (fica para a tarefa `D-07`). Não implementar login de motoristas (isso é da `C-02`).

## 3. Passo a Passo (Ordens Simples)
1. **Criar migração Flyway:** Crie `V1_2_<AAAAMMDDHHmm>__c_roles.sql` para suportar papéis múltiplos/normalizados em `web_user`, garantindo que o `ADMIN` existente seja migrado sem perder acesso.
2. **Criar pacote `identity/`:**
   - `Roles.java`: constantes dos papéis (`ADMIN`, `OPERADOR`, `FINANCEIRO`, `SUPORTE`, `INTEGRACAO`).
   - `CurrentUser.java`: utilitário que retorna `id`, `username`, `roles` (e `tenantId` futuro) do contexto autenticado.
   - `WebUserAdminService`: criar, desativar, alterar papel, trocar senha **sempre com BCrypt** e gerar/rotacionar credencial de API (exibida apenas uma vez na geração).
3. **Corrigir `WebUserService.changePassword`:** Garanta que toda persistência de senha passe pelo `PasswordEncoder` (`BCrypt`).
4. **Atualizar `SecurityConfiguration` e `ApiAuthenticationManager`:**
   - Ative `@EnableMethodSecurity`.
   - Substitua `authenticated()` genérico em `/api/**` por regras explícitas por papel conforme seção 4.6 do `INTEGRACAO.txt`.
   - Exija `OPERADOR` ou `ADMIN` para `/api/v1/operations/**`.
5. **Atualizar documentação:** Publique a matriz definitiva papel × permissão em `planejamento/INTEGRACAO.txt`.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Negação por padrão (*Deny by Default*): rotas novas não ficam abertas nem liberadas para qualquer autenticado.
- [ ] Teste automatizado comprova que `changePassword` grava hash `BCrypt` (nunca texto plano).
- [ ] Credencial de API armazenada apenas em hash `BCrypt`, nunca retornada novamente após criação.
- [ ] Operador desativado perde acesso imediato no painel e na API.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Erros de permissão (`403 Forbidden`) na API retornam resposta clara em pt-BR (sem stacktrace).
- [ ] Migração preserva 100% o acesso do usuário `admin` já cadastrado no banco.
- [ ] Serviço `WebUserAdminService` tem assinatura limpa e documentada para ser consumido na tela da `D-07`.

## 6. Validação & Critério de Conclusão
- Rodar testes de autorização (`MockMvc` / Spring Security) cobrindo cada papel × grupo de endpoints (`200`/`403`).
- Rodar teste específico verificando hash `BCrypt` em criação e troca de senha.
- Validar migração em banco vazio e em banco já populado com o admin inicial.

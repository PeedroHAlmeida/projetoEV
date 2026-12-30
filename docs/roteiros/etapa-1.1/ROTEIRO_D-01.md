# Roteiro de Resolução para IA — D-01: Externalizar Senhas e Segredos do Repositório

**Etapa:** 1.1 (MVP) | **Escopo:** `[Infra]` | **Prioridade:** Crítica | **Dependências:** Nenhuma

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (regras globais de segurança e fluxo linear).
2. `planejamento/INTEGRACAO.txt` (seções 3 e 5 — `application.yml`, `SteveProperties`).
3. `planejamento/GRUPO_D.txt` (tarefa `D-01`).
4. Arquivos-alvo: `src/main/resources/application*.properties`, `src/main/resources/application.yml`, `docker-compose.yml`, `k8s/yaml/Deployment.yaml`, `service/GithubReleaseCheckService.java`, `.gitignore`.

## 2. Objetivo & Fronteiras
- **Fazer:** Eliminar toda credencial/senha padrão versionada no repositório, lendo valores sensíveis de variáveis de ambiente / secret manager, criar `.env.example`, usar `Secret` no Kubernetes, desligar `GithubReleaseCheckService` por padrão em `prod` e adicionar scan `gitleaks` no CI.
- **NÃO fazer:** Não implementar recusa de senha fraca do admin no `WebUserService.afterStart` (fica para a tarefa `C-03`). Não alterar `pom.xml` nesta tarefa.

## 3. Passo a Passo (Ordens Simples)
1. **Mapear todos os segredos:** Localize todas as ocorrências de senhas/credenciais (`auth.password`, `db.password`, `MYSQL_PASSWORD`, keystore, CA, SMTP) nos arquivos de configuração e infra.
2. **Trocar por placeholders de ambiente:** Substitua valores fixos em `application-prod.properties`, `application-docker.properties`, `application-kubernetes.properties` e `docker-compose.yml` por variáveis de ambiente (ex.: `${STEVE_DB_PASSWORD}`, `${STEVE_ADMIN_PASSWORD}`), sem defaults inseguros em `prod`.
3. **Criar `.env.example` e proteger `.gitignore`:** Adicione `.env` ao `.gitignore` e crie `.env.example` com todas as variáveis documentadas e comentários claros em pt-BR explicando como gerar valores seguros.
4. **Atualizar Kubernetes:** Altere `k8s/yaml/Deployment.yaml` para ler segredos via `secretKeyRef` (e crie um exemplo `k8s/yaml/Secret.example.yaml` sem valores reais).
5. **Desligar checagem externa em prod:** Configure `GithubReleaseCheckService` para ficar desabilitado por padrão no perfil `prod` (controlável por propriedade).
6. **Adicionar `gitleaks`:** Inclua etapa de scan de segredos (`gitleaks`) no workflow do GitHub Actions e documente todas as variáveis em `docs/configuracao-ambiente.md`.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Zero senhas reais ou padrão (`1234`, `changeme`) em perfis `prod`, `docker` e `kubernetes`.
- [ ] `.env` listado no `.gitignore` para impedir commit acidental.
- [ ] `gitleaks` configurado e passando sem achados.
- [ ] Nenhuma variável sensível impressa nos logs de inicialização.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] `.env.example` claro, comentado em pt-BR e pronto para copiar (`cp .env.example .env`).
- [ ] Se faltar variável obrigatória em `prod`, a aplicação falha na subida com mensagem clara indicando qual variável está faltando.
- [ ] Perfil `dev` continua simples de rodar localmente após copiar `.env.example`.

## 6. Validação & Critério de Conclusão
- Rodar `gitleaks` (zero achados).
- Subir o ambiente apenas com variáveis de ambiente e confirmar que a aplicação inicializa corretamente.
- Confirmar que toda variável nova está documentada.

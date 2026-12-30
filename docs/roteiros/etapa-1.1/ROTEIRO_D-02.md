# Roteiro de Resolução para IA — D-02: Build Reprodutível e Docker Autossuficiente

**Etapa:** 1.1 (MVP) | **Escopo:** `[Infra]` | **Prioridade:** Crítica | **Dependências:** `D-01`

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (especialmente regra `CF-01` do `pom.xml`).
2. `planejamento/INTEGRACAO.txt` (seções 3 e 5).
3. `planejamento/GRUPO_D.txt` (tarefa `D-02`).
4. Arquivos-alvo: `pom.xml`, `Dockerfile`, `k8s/docker/Dockerfile`, `docker-compose.yml`, `mvnw`, `.mvn/`.

## 2. Objetivo & Fronteiras
- **Fazer:** Desacoplar Flyway/jOOQ codegen da necessidade de um banco externo já rodando, criar `Dockerfile` multi-stage autossuficiente (usuário não-root + healthcheck), remover `Dockerfile.bak`, `mvnw.bak` e o volume `.:/code`, e corrigir `k8s/docker/Dockerfile` removendo segredos de `ARG`/`build-args`.
- **NÃO fazer:** Não adicionar dependências de tarefas futuras (Actuator/SDK gateway entram nas tarefas `B-10`/`C-07`). Não quebrar o build local com banco já existente.

## 3. Passo a Passo (Ordens Simples)
1. **Limpar resíduos do fork:** Remova `Dockerfile.bak` e `mvnw.bak` do repositório.
2. **Desacoplar geração jOOQ/Flyway no `pom.xml`:** Configure geração de código jOOQ usando Testcontainers (MariaDB/MySQL efêmero) ou banco efêmero durante o build, mantendo um perfil para build local contra banco existente.
3. **Criar `Dockerfile` multi-stage:**
   - Estágio 1 (`builder`): imagem JDK 25 que compila e empacota `target/steve.war` usando `mvnw` (com cache de dependências).
   - Estágio 2 (`runtime`): imagem JRE 25 enxuta, copiando apenas `steve.war`, executando como **usuário não-root** e com instrução `HEALTHCHECK`.
4. **Atualizar `docker-compose.yml`:** Remova o bind-mount `.:/code` do serviço `app`, use `.env` (da `D-01`) e configure `depends_on` com `condition: service_healthy` no MariaDB.
5. **Corrigir `k8s/docker/Dockerfile`:** Elimine qualquer senha ou credencial passada via `ARG` / `build-arg`.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Container runtime executa como usuário **não-root** (`USER`).
- [ ] Zero credenciais em `ARG`, `ENV` estático ou camadas intermediárias do Docker (`docker history` limpo).
- [ ] Imagem final contém apenas JRE + WAR (sem compilador, código-fonte ou cache Maven).

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Um desenvolvedor novo executa `git clone` + configura `.env` + `docker compose up --build` e o sistema sobe sem passos manuais extras.
- [ ] Build local no Windows (`mvnw.cmd package`) continua funcionando e documentado.
- [ ] `HEALTHCHECK` reflete se o servidor realmente está respondendo.

## 6. Validação & Critério de Conclusão
- Testar `docker compose up --build` em um clone limpo (sem `target/` prévio).
- Confirmar `docker exec <container> whoami` não retorna `root`.
- Confirmar que o build no CI funciona sem banco externo pré-provisionado.

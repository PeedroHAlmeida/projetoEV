# Roteiro de Resolução para IA — D-03: CI/CD, Testes Automáticos e Observabilidade Base

**Etapa:** 1.1 (MVP) | **Escopo:** `[Infra]` | **Prioridade:** Alta | **Dependências:** `D-02`

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` e `planejamento/INTEGRACAO.txt` (seção 6.2 — `CODEOWNERS`, seção 6.5 — ambientes).
2. `planejamento/GRUPO_D.txt` (tarefa `D-03`).
3. Arquivos-alvo: `.github/workflows/*`, `src/main/resources/logback-spring*.xml`, pasta `infra/`.

## 2. Objetivo & Fronteiras
- **Fazer:** Adaptar pipelines do GitHub Actions ao fork (build, `*Test`, `*IT` em MySQL e MariaDB com grupos da porta 8080 isolados, Checkstyle, licença, PMD, SpotBugs, Trivy, `gitleaks`, job preparado para E2E da `B-11`, publicação de imagem e deploy em homologação), configurar logs em JSON e stack base Prometheus/Grafana em `infra/`.
- **NÃO fazer:** Não implementar as métricas Micrometer/Actuator dentro do Java (fica para a tarefa `B-10`).

## 3. Passo a Passo (Ordens Simples)
1. **Revisar workflows atuais:** Remova referências específicas do repositório upstream em `.github/workflows/`.
2. **Montar pipeline de PR obrigatório:** Inclua jobs para:
   - Compilação e testes unitários (`*Test`).
   - Testes de integração (`*IT`) em matriz MySQL 8 e MariaDB 10.11 (separando testes que disputam a porta 8080).
   - Qualidade: Checkstyle, `license:check`, PMD e SpotBugs.
   - Segurança: `gitleaks` (segredos) e `Trivy` (dependências e imagem Docker).
4. **Configurar pipeline de `main`:** Build e push da imagem Docker versionada (SHA + tag) e etapa de deploy automático para homologação.
5. **Logs estruturados e stack de observabilidade:** Configure `logback-spring.xml` com saída JSON em perfis `prod`/`docker`/`kubernetes` (sem logar PII) e adicione arquivos base de Prometheus/Grafana em `infra/observability/`.

## 4. Checklist de Segurança (Obrigatório)
- [ ] `Trivy` bloqueia ou alerta CVEs críticas/altas na imagem e dependências.
- [ ] `gitleaks` roda em todo PR.
- [ ] Permissões mínimas (`permissions: contents: read`) nos workflows do GitHub Actions e segredos lidos apenas de GitHub Secrets.
- [ ] Logs JSON não imprimem senhas, tokens ou dados pessoais.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Mensagens de falha no CI são claras (qual check falhou: checkstyle, teste, Trivy).
- [ ] Cache Maven habilitado no CI para manter builds rápidos.

## 6. Validação & Critério de Conclusão
- Abrir PR de teste e validar que todos os checks rodam e ficam verdes.
- Confirmar geração de imagem versionada após merge na `main`.

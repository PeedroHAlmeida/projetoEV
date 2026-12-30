# Roteiro de Resolução para IA — D-06: Padrões da API REST v1 e Endpoints Base

**Etapa:** 1.1 (MVP) | **Escopo:** `[Back]` | **Prioridade:** Crítica | **Dependências:** Partes 1 e 2 sem bloqueio (usar stubs de papel até `C-01`); Parte 3 após `C-04`, `C-05`, `C-06`, `C-07`

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (Seções 4, 5 e 6 — padrões de API e RFC 7807).
2. `planejamento/INTEGRACAO.txt` (seções 4.4, 4.5 e 4.6 — padrões, lista de endpoints e matriz de papéis).
3. `planejamento/GRUPO_D.txt` (tarefa `D-06`).
4. Arquivos-alvo: `web/api/*`, `web/dto/*`, `web/api/ApiControllerAdvice.java`, `config/ApiDocsConfiguration.java`, `api-docs.json`.

## 2. Objetivo & Fronteiras
- **Fazer:**
  1. Implementar o padrão global da API v1: paginação (`?page=0&size=50&sort=...` → `{"items", "page", "size", "total"}`), erros RFC 7807 (`application/problem+json`), datas ISO-8601 UTC, dinheiro `{"amount","currency"}` e documentação OpenAPI.
  2. Expor endpoints REST v1 sobre serviços existentes: `/api/v1/chargepoints` (+ conectores), `/api/v1/users`, `/api/v1/reservations`, `/api/v1/chargingProfiles`.
  3. Conforme os serviços comerciais e de identidade forem concluídos (`C-01`, `C-04`, `C-05`, `C-06`, `C-07`), expor `/api/v1/webUsers`, `/api/v1/locations`, `/api/v1/tariffs`, `/api/v1/tariffs/quote` e `/api/v1/me/**`.
- **NÃO fazer:** Não implemente `/api/v1/auth/**`, `/api/v1/payments/webhooks/**` nem `/ocpi/**` (ficam para `C-02`, `C-07` e `C-19`). Não duplique regras de negócio nos controllers — apenas delegue aos serviços de domínio.

## 3. Passo a Passo (Ordens Simples)
1. **Padronizar erros (RFC 7807):** Atualize `ApiControllerAdvice` para retornar `ProblemDetail` (`application/problem+json`) com `type`, `title`, `status`, `detail`, `instance` e campo `errors` estruturado para falhas de Bean Validation (sem expor stacktraces).
2. **Criar utilitário de paginação:** Crie DTO genérico `PageResponse<T>` (`items`, `page`, `size`, `total`) com limite máximo de `size` (ex.: 100) para evitar abuso.
3. **Implementar controllers sobre serviços existentes:** Crie controllers e DTOs (separados das entidades internas) para `chargepoints`, `users`, `reservations` e `chargingProfiles`, usando `ObjectProvider` para contratos ainda sem implementação real (como `ChargePointStatusQuery`).
4. **Aplicar checagem de papel:** Anote todos os endpoints com os papéis exigidos na seção 4.6 de `INTEGRACAO.txt` e documente no OpenAPI (`@Operation`, `@SecurityRequirement`).
5. **Atualizar `api-docs.json` e testes MockMvc:** Gere o OpenAPI atualizado e crie testes `MockMvc` cobrindo sucesso, validação (`400`), não autenticado (`401`), sem permissão (`403`) e não encontrado (`404`).

## 4. Checklist de Segurança (Obrigatório)
- [ ] Todos os endpoints exigem papel explícito (zero endpoints administrativos abertos).
- [ ] `size` de paginação limitado (ex.: máx. 100) e parâmetros de `sort` validados contra allowlist (evita SQL/property injection).
- [ ] Respostas nunca expõem hashes de senha, chaves de API ou stacktraces internos.
- [ ] Todo payload de entrada validado com `@Valid`.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Mensagens de validação em pt-BR apontando exatamente o campo inválido e o motivo.
- [ ] Nomes de campos consistentes em `camelCase` e datas sempre em ISO-8601 UTC.
- [ ] Swagger UI / `api-docs.json` atualizado e idêntico ao gerado no CI.

## 6. Validação & Critério de Conclusão
- Rodar todos os testes `MockMvc` (incluindo matriz de autorização por papel).
- Validar que o `api-docs.json` versionado não diverge do OpenAPI gerado em tempo de execução.

# Roteiro de Resolução para IA — D-07 (Parte 1): Traduzir Painel para pt-BR e Atualizar Bibliotecas JS

**Etapa:** 1.1 (MVP) | **Escopo:** `[Front]` | **Prioridade:** Alta | **Dependências:** Nenhuma

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (Seção 5 — Usabilidade, pt-BR, WCAG 2.1 AA, zero JS com CVE alta).
2. `planejamento/INTEGRACAO.txt` (seção 3 — manter as views do console OCPP `op*/` intactas e atualizar o layout/header/menu `00-header.jsp`).
3. `planejamento/GRUPO_D.txt` (tarefa `D-07`).
4. Arquivos-alvo: `src/main/webapp/WEB-INF/views/**` (exceto `op12/`, `op15/`, `op16/`, `op-forms/`, `tasks.jsp`, `taskResult.jsp`, `events-certs/`), `src/main/webapp/static/**`.

## 2. Objetivo & Fronteiras
- **Fazer (Parte 1):** Configurar internacionalização (i18n) no Spring MVC com **pt-BR como idioma padrão** (inglês opcional), traduzir 100% dos textos das telas do painel, substituir/atualizar `jQuery 2.0.3` e `jQuery UI` vulneráveis, melhorar responsividade básica e preparar o menu (`00-header.jsp`) para exibir itens por papel.
- **NÃO fazer:** Não altere regras ou views do console OCPP (`op*/`) nesta etapa. As telas comerciais novas (locais, tarifas, carteira, pagamentos) entram na **Parte 2** (`Etapa 1.3`).

## 3. Passo a Passo (Ordens Simples)
1. **Configurar i18n no Spring MVC:** Adicione `MessageSource` com `messages_pt_BR.properties` (padrão) e `messages_en.properties`, mais `LocaleResolver` permitindo alternar idioma sem quebrar URLs.
2. **Externalizar e traduzir textos:** Substitua textos fixos em inglês nas views do painel por `<spring:message code="..."/>` em português natural e claro (ex.: "Estações de Recarga", "Transações", "Tags RFID", "Configurações").
3. **Atualizar/remover bibliotecas JS vulneráveis:** Substitua `jQuery 2.0.3` pela versão estável mais recente sem CVEs (ou remova dependências obsoletas de jQuery UI / `stupidtable`), testando ordenação de tabelas, datepickers e modais.
4. **Melhorar usabilidade e acessibilidade:** Garanta `<label for="...">` em todos os campos de formulário, contraste adequado, feedback claro de sucesso/erro após salvar e layout utilizável em telas menores.
5. **Preparar menu dinâmico por papel:** Estruture `00-header.jsp` usando tags do Spring Security (`sec:authorize`) para ocultar seções que o papel logado não pode acessar.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Nenhuma biblioteca JS em `static/` com CVE crítica ou alta.
- [ ] Escape XSS garantido em todas as saídas JSP (`<c:out>` / `fn:escapeXml`, nunca injetar texto do usuário sem escape em HTML/JS).
- [ ] Proteção CSRF preservada em todos os formulários `POST`.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] 100% da navegação, botões, títulos e mensagens de validação em pt-BR claro.
- [ ] Formulários preservam valores digitados em caso de erro de validação e destacam o campo com problema.
- [ ] Tabelas, filtros e botões continuam funcionando perfeitamente após atualizar jQuery.

## 6. Validação & Critério de Conclusão
- Subir o painel localmente, percorrer todas as telas principais e validar zero erros no console do navegador.
- Confirmar ausência de CVEs altas nas bibliotecas estáticas.
- Confirmar que todos os textos visíveis nas telas do painel estão em pt-BR.

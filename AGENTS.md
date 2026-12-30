# AGENTS.md — Guia Mestre de Engenharia e IA (Projeto EV / CSMS SteVe)

> **Leia este arquivo inteiro antes de propor ou escrever qualquer linha de código.**
> Este documento acopla todo o projeto **Projeto EV** (evolução comercial do CSMS open-source SteVe) para **um único time executando as tarefas de forma linear**, com regras simples, diretas e inegociáveis inspiradas em padrões de Big Techs (Google Engineering Practices, OWASP ASVS, Stripe API Design, 12-Factor App e WCAG 2.1 AA).

---

## 1. Visão Geral do Projeto
- **Produto:** CSMS (*Charging Station Management System*) comercial para recarga de veículos elétricos (EV), construído sobre o fork de `steve-community/steve` (`3.15.0-SNAPSHOT`).
- **Stack:** Java 25, Spring Boot 4.1.1 (Jetty embutido), Spring WebSocket (OCPP-J), Apache CXF (OCPP SOAP), Spring Security, jOOQ (geração de código a partir do banco), Flyway, MariaDB 10.11 / MySQL 8, JSP/jQuery (MVP) → SPA + PWA (Etapa 2).
- **Ambiente do time:** Windows. Use `mvnw.cmd` no PowerShell (ou `./mvnw` no Git Bash).
- **Documentos-fonte obrigatórios:**
  1. `AGENTS.md` (este arquivo — regras globais)
  2. `planejamento/INTEGRACAO.txt` (contratos de serviços/eventos, arquitetura modular e pontos de atenção)
  3. `ROTEIRO_<ID>.md` (roteiro passo a passo da tarefa atual no Trello / `docs/roteiros/`)
  4. `planejamento/GRUPO_<B|C|D>.txt` (referência técnica original do escopo da tarefa)

---

## 2. Protocolo Obrigatório de Execução (Fluxo Linear de Time Único)

Siga sempre esta ordem, sem pular etapas:

1. **Ler o contexto antes de agir:** Leia `AGENTS.md`, o `ROTEIRO_<ID>.md` da tarefa, os contratos relevantes em `planejamento/INTEGRACAO.txt` e os arquivos-alvo do código.
2. **Respeitar o escopo da tarefa atual:** Resolva apenas o objetivo da tarefa atual para manter PRs pequenos, seguros e fáceis de revisar. Não misture funcionalidades de tarefas futuras no mesmo PR.
3. **Planejar mudanças mínimas e modulares:** Prefira código novo em pacotes novos (`identity/`, `location/`, `billing/`, `payment/`, `report/`, `observability/`, `smartcharging/`). Alterações em arquivos originais do SteVe devem ser mínimas, cirúrgicas e comentadas (facilita sincronização futura com o upstream).
4. **Implementar com foco em Segurança e Usabilidade:** Aplique todas as regras das Seções 4 e 5 abaixo enquanto escreve o código.
5. **Testar localmente:** Escreva testes unitários e/ou de integração (`*Test`, `*IT`) cobrindo caminho feliz, erro, borda e segurança.
6. **Validar qualidade antes do PR:** Rode checkstyle, licença e testes; garanta zero segredos expostos, zero regressões e documentação atualizada.

---

## 3. Organização Modular e Regras Técnicas contra Conflitos

Mesmo operando como **um único time**, mantenha os módulos desacoplados e siga estas regras para evitar regressões e conflitos de merge:

- **Separação de módulos:**
  - **OCPP / Tempo Real:** `ocpp/**`, `messaging/**`, `CentralSystemService16_Service`, `ChargePoint*`, `Transaction*`, `Reservation*`, `ChargingProfile*`, `TaskStore*`, `Certificate*`, `observability/`, `smartcharging/`.
  - **Negócio / Identidade / Segurança:** `SecurityConfiguration`, `ApiAuthenticationManager`, `WebUser*`, `AuthTagService*`, `OcppTag*`, `User*`, `identity/`, `customer/`, `location/`, `billing/`, `payment/`, `tenant/`, `audit/`, `fiscal/`, `ocpi/`.
  - **API / UI / Relatórios / Infra:** `web/**`, `webapp/**`, `frontend-*`, `report/`, `webhook/`, `notification/`, `MailService*`, `pom.xml`, `application*.yml/properties`, `Dockerfile*`, `docker-compose.yml`, `k8s/`, `.github/`, `docs/`.
- **Ordem linear em arquivos sensíveis (1 PR por vez):**
  - **`pom.xml`:** Só adicione dependências novas após concluir **D-02** (build reprodutível), sempre com justificativa e licença compatível.
  - **`CentralSystemService16_Service`:** Siga a ordem linear `B-02 → B-03 → B-05 → B-06 p.2 → B-15`.
  - **`SecurityConfiguration`:** Siga a ordem linear `C-01 → C-02 → C-03 → C-09 → C-10 → C-11`.
- **Integridade do banco (Flyway):**
  - Crie sempre um arquivo novo no padrão `V1_2_<AAAAMMDDHHmm>__<descricao>.sql`.
  - **NUNCA** edite uma migração já mesclada na `main`. Teste em banco vazio e populado.
  - Não altere tabelas core do SteVe (`charge_box`, `transaction_start`, `transaction_stop`) para dados comerciais — use tabelas satélites (`charge_box_location`, `charging_session_charge`, `transaction_energy`).
- **Acoplamento limpo:** Módulos se comunicam por interfaces de serviço e eventos Spring (`OcppTransactionFinalized`, `RemoteChargingCommands`, `ChargePointStatusQuery`, `LocationService`, `TariffService`), nunca misturando escrita entre domínios.
- **Feature Flags:** Toda mudança que altere comportamento padrão (cobrança, bloqueio por saldo, endurecimento OCPP, novo painel) entra **desligada por padrão (`false`)** via propriedade de configuração.

---

## 4. Regras Inegociáveis de Segurança (OWASP ASVS + Padrão Big Tech)

1. **Zero segredos no código:** Nunca faça commit de senhas, tokens, chaves privadas, keystores, credenciais de banco/SMTP/gateway. Leia tudo de variáveis de ambiente ou secret manager (12-Factor App).
2. **Senhas sempre com hash forte:** Use `BCrypt` (nunca texto plano, MD5 ou SHA-1). Nunca logue senhas, tokens JWT, chaves de API ou cabeçalhos `Authorization`.
3. **Privilégio mínimo e negação por padrão (Deny by Default):**
   - Toda rota nova da API ou painel deve exigir autenticação e checagem explícita de papel (`@PreAuthorize` / `SecurityConfiguration`).
   - Nunca confie apenas em `authenticated()` para operações sensíveis ou comandos OCPP.
4. **Validação rigorosa na fronteira:** Valide todos os DTOs com Bean Validation (`@Valid`, limites de tamanho, faixas numéricas, regex). Trate entrada externa como não confiável.
5. **SQL seguro:** Use exclusivamente **jOOQ parametrizado**. Proibido concatenar strings em SQL.
6. **Idempotência e integridade financeira (padrão Stripe):**
   - Eventos, cobranças, débitos de carteira e webhooks de pagamento devem ser **idempotentes** (mesma chave/revisão nunca cobra ou credita duas vezes).
   - Valores monetários sempre em `BigDecimal` com moeda explícita (`BRL`), nunca `float` ou `double`.
   - Energia sempre em inteiro `Wh` (`Long`), onde desconhecido é `NULL` (nunca `0`).
7. **Privacidade e LGPD nos logs:** Nunca registre e-mail, telefone, CPF, nome completo ou payload sensível em claro nos logs. Use IDs técnicos (`transactionPk`, `chargeBoxId`, `userId`).
8. **Proteção contra abuso e transporte seguro:**
   - Exija HTTPS/WSS em produção, headers de segurança (`CSP`, `HSTS`, `X-Frame-Options`, `Referrer-Policy`) e cookies `Secure; HttpOnly; SameSite`.
   - Aplique rate limiting em login, API e handshakes OCPP.
9. **Resiliência OCPP:** Um erro interno no CSMS (ex.: falha de cálculo ou listener) **nunca** pode corromper ou quebrar a resposta protocolar esperada pela estação de recarga.

---

## 5. Regras Inegociáveis de Usabilidade, UX e DX

1. **Idioma padrão pt-BR:** Toda interface voltada ao operador ou motorista, e-mails, recibos e mensagens de erro voltadas ao usuário final devem estar em **português claro (pt-BR)**, sem jargões técnicos expostos.
2. **Erros claros e padronizados (RFC 7807):** Toda API REST v1 deve devolver `application/problem+json` com `type`, `title`, `status`, `detail`, `instance` e lista `errors` por campo (sem stacktrace em produção!).
3. **Defaults seguros e Fail-Fast:** Se faltar variável obrigatória ou houver senha padrão fraca (`admin/1234`) em perfil `prod`, a aplicação deve **falhar imediatamente na subida** com mensagem clara explicando qual variável configurar.
4. **Feedback imediato e estados claros na UI:**
   - Toda ação assíncrona (comando OCPP, pagamento, relatório) deve mostrar estado (`Carregando`, `Sucesso`, `Erro acionável`).
   - Formulários devem validar antes e depois do envio, destacando o campo exato com instrução de correção.
5. **Acessibilidade e responsividade (WCAG 2.1 AA):**
   - Contraste legível, navegação por teclado, `<label>` associado a todo input, botões com texto descritivo e layout funcional em telas móveis e desktop.
6. **Zero bibliotecas JS vulneráveis:** Não adicione nem mantenha bibliotecas frontend com CVEs altas conhecidas.
7. **Compatibilidade retroativa:** Não quebre endpoints existentes, CSV atual de transações, nem carregadores OCPP já conectados.

---

## 6. Padrões Técnicos de Código e API

- **API REST v1 (`/api/v1`):** JSON em `camelCase`, datas sempre em **ISO-8601 UTC**, dinheiro como `{"amount": "12.34", "currency": "BRL"}`, paginação `?page=0&size=50&sort=campo,asc` retornando `{"items": [], "page": 0, "size": 50, "total": 123}`.
- **Eventos Spring:** Eventos pós-commit do núcleo OCPP (`OcppTransactionFinalized`) são consumidos com `@EventListener` + `@Async` (NUNCA `@TransactionalEventListener`).
- **Configuração:** Nunca adicione campos diretamente em `SteveProperties.java` (crie sua própria classe `@ConfigurationProperties` no prefixo do domínio: `steve.ocpp.*`, `steve.billing.*`, `steve.security.*`, `steve.identity.*`).
- **Datas em código novo:** Use sempre `java.time` (`Instant`, `OffsetDateTime`) em UTC. Evite introduzir novos usos de Joda-Time.
- **Cabeçalho de licença:** Todo arquivo `.java` novo deve conter o cabeçalho GPL v3 (`LICENSE-HEADER.txt`).

---

## 7. Fluxo Git Obrigatório (Versionamento Seguro)

1. **Nunca faça push diretamente para `main`:** Crie sempre uma branch descritiva (`feature/<nome>`, `fix/<nome>`, `refactor/<nome>`).
2. **Commits pequenos e frequentes:** Use o padrão **Conventional Commits** (`feat`, `fix`, `refactor`, `docs`, `test`, `chore`) com mensagens claras.
3. **Verifique o status sempre:** Rode `git status` antes e depois de cada operação Git.
4. **Preserve o trabalho existente:** Nunca sobrescreva ou descarte alterações sem autorização explícita.
5. **Integração via Pull Request:** Revise o diff, confirme que build/testes passam e integre à `main` exclusivamente via Pull Request.

---

## 8. Checklist Final Antes de Concluir Qualquer Tarefa

- [ ] Li `AGENTS.md`, `INTEGRACAO.txt` e o `ROTEIRO_<ID>.md` da tarefa?
- [ ] Mantive o PR focado apenas no escopo da tarefa atual (sem misturar tarefas futuras)?
- [ ] Nenhum segredo, senha, token ou dado pessoal (PII) foi hardcoded ou logado?
- [ ] Toda entrada externa está validada e toda rota/operação tem controle de acesso explícito?
- [ ] Mensagens de erro e textos da interface são claros, acionáveis e em pt-BR?
- [ ] Testes unitários e de integração (`mvnw.cmd test` / `*IT`) foram criados e passam?
- [ ] Checkstyle, cabeçalho de licença e build passam sem erros?
- [ ] A tarefa atende 100% do critério de **Conclusão** descrito no roteiro e no cartão do Trello?

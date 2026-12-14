# Via Media API (via-media-ms): contexto para o Claude

Back-end da plataforma Via Media (publicidade em carros: marcas, agências, frotas, motoristas, instaladores).
Responda sempre em português; mensagens da API em **pt-PT**. O sistema inteiro tem prazo curto (até ~fim de janeiro
de 2027): prefira a solução mais simples que cumpra o card.

## Repositórios (pasta `C:\Codagis`)

| Pasta | O que é | Pode alterar? |
|---|---|---|
| `via-media-ms` | Esta API (Spring Boot) | Sim |
| `via-media-web` | Front-end (React Router + Capacitor), feito por **outra pessoa** | **Não**: só ler. Problemas do front vão como comentário/revisão, nunca como correção |
| `via-media-prototipo` | Protótipo de referência das telas | **Não**: só ler |

## Documentação (ler por secção, com `grep -n`, nunca inteira)

- `Docs/HISTORIAS_POR_TELA.md`: um bloco por card `T-AA.NN` com critérios, tarefas e a linha **«Estado do back-end»**.
- `Docs/HISTORIAS_DE_USUARIO.md`: as `US-xx.xx` citadas na «Origem» do card.
- `Docs/PERGUNTAS_VIAMEDIA.md`: perguntas `❓`/`PA-NN` e as decisões já tomadas.
- `Docs/NORMAS_DE_DESENVOLVIMENTO.md`: normas obrigatórias (ler só a secção relevante).
- `Docs/MODELO_PULL_REQUEST.md`: modelo do texto do PR.
- `README.md`: uma secção por funcionalidade (ex.: «Estado da conta (T-00.05)»).
- `Docs/postman/`: uma collection por funcionalidade e, quando é preciso preparar dados, um `*-dev.sql`.

## Stack e normas essenciais

- Java 25, Spring Boot 4.2, Hibernate 7, Flyway, PostgreSQL 17, Keycloak 26.6 (OIDC, segundo fator TOTP).
- Pacotes por módulo: `entity`, `vo`, `enums`, `dto`, `repository`, `service`, `controller` (e `config`, `job`).
- Cada classe nova tem **só** o Javadoc da classe com `@author kauaferr0412`, `@version 1.0.0`,
  `@since <data de hoje dd/MM/aaaa>`; nenhum outro comentário.
- Sem `else`, sem ternário, sem setters no domínio (métodos de negócio na entidade).
- Pedidos como `record` com bean validation; enums implementam `DomainEnum` (e `LifecycleEnum` se tiverem estados).
- Repositories: `XRepository` + `XCustomRepository` + `XRepositoryImpl` com `NamedParameterJdbcTemplate`, SQL em
  text block, aliases de 3 letras, valores fixos em variáveis locais com nome em português, `BeanPropertyRowMapper`.
- Mudança de esquema só por migration nova em `src/main/resources/db/migration` (ver o último `V*` antes de criar).
- Erros em `ProblemDetail`: validação → 400 `invalid_request` com `fields` (todos os erros numa só resposta);
  regra de negócio (`DomainGuard`/`DomainRuleViolationException`) → 422 `domain_rule_violation`.
- Endpoints novos protegidos, com teste do caminho feliz **e** de erro/acesso negado.

## Testes

- `.\mvnw.cmd -q clean test` (PostgreSQL embutido, sem Docker). Conferir o total somando
  `target/surefire-reports/*.xml` (testes, falhas, erros).
- `PostgresTestSupport` (integração) e `SecurityTestSupport` (`person(roles, consumer)`, `bearer(subject[, claims])`,
  `withSecondFactor()`, `users`, `organizations`, `transactions`); Keycloak com `@MockitoBean KeycloakAdminClient`.
- Dados de campanha para testes: `support/CampaignTestData`.

## Ambiente local do utilizador (não mexer)

- A API do utilizador corre no **IntelliJ, porta 8080**, e o Postgres nativo na **5432**: não arrancar, parar nem
  escrever neles. Para dados de teste, entregar SQL para o utilizador correr.
- Keycloak em `http://localhost:8180`, Mailpit em `http://localhost:8025` (Docker, `compose.yaml`).
- Depois de mudar de branch é preciso **Build → Rebuild Project** (ou `.\mvnw.cmd clean compile`): classes velhas em
  `target/` dão erros como rotas 404 ou propriedades a `null`.
- Nunca mostrar `.env`, valores do `application-dev.yml`, chaves (R2, Trello) nem dados pessoais do utilizador.
- Não descarregar imagens Docker nem ficheiros sem autorização.

## Git, PR e Trello

- Branch `<TIPO>_<4_PALAVRAS>` (ex.: `FEAT_CRIANDO_PERFIL_E_SEGURANCA`) a partir da `master` atualizada.
- Commit Conventional Commits (`feat(identity): adiciona ...`), terminado com
  `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- **Commit, push, PR, comentar ou mover cards só quando o utilizador pedir.** Não há `gh`: o utilizador abre os PRs.
- Texto do PR: segue `Docs/MODELO_PULL_REQUEST.md`, endpoint a endpoint (método, rota, quem pode, pedido, respostas e
  erros), em markdown cru, terminado com `🤖 Generated with [Claude Code](https://claude.com/claude-code)`.
- Trello: quadro `https://trello.com/b/8AOasmMi/via-media`. Cada card tem o par «Front» e «Back».
  Chaves da API nas variáveis de utilizador do Windows `TRELLO_KEY` e `TRELLO_TOKEN`: usar sem nunca as imprimir.
  Para ler um card: `powershell -NoProfile -File .claude/trello-card.ps1 "T-AA.NN Back"` (ou o link), sem navegador.
  Não alterar cards que não foram criados pelo Claude; comentários só quando pedidos.

## Ao terminar um card de back-end

1. Testes novos + suite inteira a passar.
2. `HISTORIAS_POR_TELA.md`: marcar o card (✅/🟡) e escrever o «Estado do back-end» (o que foi feito e o que falta).
3. `README.md`: secção da funcionalidade. `Docs/postman/`: collection (e `*-dev.sql` se preciso).
4. Texto do PR e o «Resultado» do card (contrato para o front), em markdown.
5. Resposta no formato: **Resumo / Arquivos alterados / Como foi testado / Riscos**.

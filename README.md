# Via Media API

Backend da Via Media: Spring Boot 4, Java 25, PostgreSQL 17 e Flyway.

## Normas do projeto

- [Normas de desenvolvimento](Docs/NORMAS_DE_DESENVOLVIMENTO.md): código, pacotes, repositories, banco, segurança, testes, branches e commits.
- [Modelo de pull request](Docs/MODELO_PULL_REQUEST.md): preencher em todo PR.

## Primeira vez

```powershell
Copy-Item .env.example .env
Copy-Item src/main/resources/application-dev.yml.example src/main/resources/application-dev.yml
```

O `.env` e o `application-dev.yml` ficam fora do Git (estão no `.gitignore`). Os valores de base apontam para
a base local `via-media-db`, com o utilizador e a palavra-passe `postgres`.

No `.env`, substitua os `altere-me` por segredos aleatórios (`KEYCLOAK_ADMIN_PASSWORD`, `KEYCLOAK_DB_PASSWORD`,
`KEYCLOAK_API_CLIENT_SECRET`) e copie o valor de `KEYCLOAK_API_CLIENT_SECRET` para
`via-media.keycloak.client-secret` no `application-dev.yml`. Para gerar um segredo:

```powershell
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(48))
```

## Base de dados e autenticação

```powershell
docker compose up -d
```

Sobe a base da aplicação, o Keycloak (com a sua própria base) e o Mailpit:

| Serviço | Endereço | Para quê |
|---|---|---|
| `db` | `localhost:5432` | PostgreSQL da aplicação |
| `keycloak` | http://localhost:8180 | Login, segundo fator, sessões. Consola em `/admin` com `KEYCLOAK_ADMIN_USER` |
| `mailpit` | http://localhost:8025 | Caixa de correio de desenvolvimento: recebe os e-mails do Keycloak |

O realm `via-media` é importado de `keycloak/realm/via-media-realm.json` **só na primeira vez** (quando a base
do Keycloak está vazia). Depois de alterar esse ficheiro, para o reimportar apague os dados do Keycloak:

```powershell
docker compose down; docker volume rm via-media_via-media-keycloak-db-data; docker compose up -d
```

Numa instalação que já tem contas e não pode ser apagada, aplique só a alteração na consola do Keycloak
(ou com `kcadm.sh` dentro do contentor). Por exemplo, as alterações do RNF-03: em **Realm settings → Themes**,
tema de login `via-media`; em **Clients**, criar `via-media-app` com os mesmos valores do ficheiro.

"Esqueci a senha" usa o fluxo próprio `via-media reset credentials` (em **Authentication**, ligado como
*Reset credentials flow*): troca só a palavra-passe e, a quem tem segundo fator, pede o código antes da nova
senha. O autenticador nunca é reposto por e-mail (o fluxo padrão do Keycloak fazia-o e acumulava
dispositivos); quem perdeu o telemóvel pede à administração, que repõe o segundo fator em Utilizadores.

O tema de login (`keycloak/themes/via-media`) tem a marca Via Media e textos em PT-PT. As páginas usam o mesmo
layout das telas de entrada do front-end (painel da marca à esquerda e formulário à direita), definido em
`template.ftl`; `login.ftl` evita o e-mail repetido num novo login. Os dois são cópias dos do tema `keycloak.v2`:
ao atualizar o Keycloak, compare-os com as versões novas. O Keycloak guarda o tema em cache, incluindo cópias
comprimidas dos CSS que sobrevivem ao reinício. Depois de alterar o tema:

```powershell
docker exec via-media-keycloak sh -c "rm -rf /opt/keycloak/data/tmp/kc-gzip-cache/*"; docker compose restart keycloak
```

Ao alterar um CSS do tema, mude também `stylesVersion` em `theme.properties`: o valor entra no endereço dos CSS
e evita que o browser (que os guarda 30 dias) continue com a versão antiga.

No primeiro arranque em `dev`, a aplicação cria a conta da plataforma e o administrador
`admin@viamedia.local`; o link de ativação (confirmar e-mail, definir palavra-passe, configurar o TOTP)
chega ao Mailpit.

Sobe o contentor `via-media-db` (PostgreSQL 17) na porta 5432, com os dados num volume. Ao arrancar, a
aplicação aplica as migrações em `src/main/resources/db/migration` e o Hibernate valida o mapeamento contra
elas (`ddl-auto: validate`): o esquema só muda por migração, nunca pelo Hibernate.

## Aplicação

No IntelliJ, corra `ViaMediaApplication` (o perfil `dev` é o de omissão). Para correr tudo em contentores
(base, Keycloak, Mailpit, API e front-end), com um comando:

```powershell
docker compose --profile app up -d --build
```

| Serviço | Endereço | Para quê |
|---|---|---|
| `api` | http://localhost:8080 | API. Documentação em `/swagger-ui.html` (perfil `dev` e este compose) |
| `web` | http://localhost:5173 | Front-end (`via-media-web`): site público pré-renderizado e aplicação; `/api` vai para o serviço `api` |

O front-end é construído a partir da pasta irmã `../via-media-web` (clone os dois repositórios na mesma
pasta, ou indique outra em `VIA_MEDIA_WEB_DIR` no `.env`). A porta `WEB_PORT` tem de ser a de
`VIA_MEDIA_WEB_URL`, o único endereço que o Keycloak e o CORS aceitam para o front-end. Para desenvolver o
front-end com recarga automática, pare o contentor (`docker compose stop web`) e corra `npm run dev:http` no
`via-media-web`: usa a mesma porta 5173 e envia `/api` para a API em `localhost:8080`.

Se já tem um PostgreSQL instalado na porta 5432, mude `POSTGRES_PORT` no `.env` (ex.: `5433`); dentro do
Docker a API liga-se sempre a `db:5432`.

A imagem da API é construída em duas fases (JDK para compilar, JRE Alpine para correr), com as camadas do
Spring Boot separadas, utilizador sem privilégios e verificação de saúde em `/actuator/health/liveness`. A do
front-end também (Node para o build, nginx sem privilégios a servir os ficheiros estáticos).

## Testes

```powershell
./mvnw test
```

Os testes sobem um PostgreSQL 17 embutido (sem Docker), aplicam as migrações e validam o mapeamento JPA,
os tipos `jsonb` e `text[]`, a proibição de dupla reserva de veículos, a auditoria automática de todas as
tabelas e as transições de estado dos enums.

Os testes de segurança assinam tokens com uma chave RSA de teste publicada num servidor HTTP local, pelo
que passam pelo mesmo descodificador e pelas mesmas validações de produção (emissor, audiência, tipo,
cliente, assinatura, algoritmo, validade, segundo fator, estado da conta, níveis de acesso, step-up,
CORS e cabeçalhos). O Keycloak é simulado com `@MockitoBean`.

## Segurança

### Quem faz o quê

- **Keycloak** trata do login: palavras-passe (Argon2, mínimo 12 caracteres com maiúsculas, minúsculas,
  números e símbolos, sem repetir as últimas 5), confirmação do e-mail, recuperação da palavra-passe,
  TOTP, proteção contra força bruta (bloqueio progressivo após 5 tentativas), sessões e eventos de login.
  Não há registo livre: as contas são criadas pela administração.
- **A API** é um resource server sem estado: só aceita tokens de acesso `RS256` do realm `via-media`, e
  cada pedido é validado contra a base de dados, que é a fonte de verdade dos níveis de acesso e do estado
  da conta. Retirar um nível de acesso ou suspender uma conta produz efeito no pedido seguinte.

### Validação de cada pedido

1. Assinatura RS256 com as chaves publicadas pelo Keycloak (qualquer outro algoritmo é recusado).
2. `iss` igual ao emissor configurado, `aud` contém `via-media-api`, `typ` = `Bearer` (recusa ID e refresh
   tokens), `azp` é um dos clientes autorizados, `exp`/`nbf` com 30 s de tolerância, `sub` presente.
3. A identidade (`sub`) tem de corresponder a uma pessoa em `user.external_subject`; conta suspensa → 401.
4. Quem tem o segundo fator ativo (e toda a equipa da Via Media) só passa com `amr` a conter `otp`; sem
   isso só acede a `/api/v1/me/**`. Conta bloqueada → só leitura e o próprio perfil.
5. Rotas `/api/v1/admin/**` exigem `PLATFORM_ADMIN` ou `PLATFORM_OPS`; criar e suspender pessoas exige
   `PLATFORM_ADMIN`. `/actuator/**` (exceto as sondas de saúde) exige `PLATFORM_ADMIN`.

Os erros seguem a RFC 9457 (`application/problem+json`) com um `code` estável:

| HTTP | `code` | Significado |
|---|---|---|
| 401 | `invalid_token` | Sem token, ou token inválido/expirado/não destinado à API |
| 401 | `account_not_provisioned` | Identidade sem pessoa na Via Media |
| 401 | `account_suspended` | Conta suspensa |
| 401 | `step_up_required` | Operação sensível: repetir o login com segundo fator (RFC 9470, `max_age`) |
| 403 | `mfa_required` | Falta o segundo fator nesta sessão (`WWW-Authenticate: ... insufficient_user_authentication`) |
| 403 | `account_blocked` | Conta bloqueada: só leitura |
| 403 | `forbidden` | Nível de acesso insuficiente |
| 502 | `identity_provider_unavailable` | O Keycloak não respondeu |
| 400 | `invalid_request` | Pedido inválido: JSON mal formado ou campos inválidos. A mensagem de cada campo ou parâmetro vem em `fields` (`{"email": "Indique um e-mail válido."}`) |
| 404 | `not_found` | Recurso ou endereço inexistente |
| 405 / 406 / 413 / 415 | `method_not_allowed`, `not_acceptable`, `content_too_large`, `unsupported_media_type` | Operação, formato ou tamanho não suportados |
| 409 | `conflict` | Conflito com o estado atual |
| 422 | `domain_rule_violation` | Regra de negócio não cumprida (`detail` explica qual) |
| 500 / 503 | `internal_error`, `service_unavailable` | Erro interno ou serviço indisponível (o `X-Request-Id` identifica o pedido) |

Os textos (`title`, `detail` e as mensagens de `fields`) vêm em português de Portugal; as mensagens das
validações estão em `src/main/resources/ValidationMessages.properties`.

### Documentação da API (OpenAPI)

Com o springdoc ligado (perfil `dev` e o `docker compose` local), a documentação fica em
`/swagger-ui.html` e o contrato em `/v3/api-docs`. O botão **Authorize** faz o login no Keycloak pelo
cliente `via-media-swagger`. Cada operação documenta também as respostas de erro no formato acima, e as
listas paginadas recebem `page` (desde 0) e `size` (1 a 100, 20 por omissão) e devolvem `content`,
`page`, `size`, `totalElements` e `totalPages`.

### Segundo fator (TOTP)

Cada pessoa liga ou desliga em `PUT /api/v1/me/security/mfa` (`{"enabled": true}`); o estado está em
`GET /api/v1/me/security/mfa`.

- **Ligar:** o Keycloak passa a pedir a configuração do TOTP (Google Authenticator, Microsoft
  Authenticator, 1Password...) no próximo login e o código em todos os seguintes.
- **Desligar:** exige um login com o segundo fator feito há menos de 5 minutos (step-up). Apaga as
  credenciais TOTP e termina todas as sessões. A equipa da Via Media não pode desligar.
- **Equipa da Via Media:** segundo fator sempre obrigatório.
- **Perdeu o telemóvel:** a administração usa `POST /api/v1/admin/users/{id}/mfa/reset`.

O token do login em que o TOTP é configurado ainda não prova o segundo fator (`amr` = `pwd`). Ao receber
`mfa_required` ou `step_up_required`, o frontend deve repetir o login com `prompt=login` (e `max_age=0`
no step-up); o Keycloak pede então a palavra-passe e o código e o novo token traz `amr` = `pwd`, `otp`.

### Clientes OIDC

| Cliente | Tipo | Uso |
|---|---|---|
| `via-media-web` | público, Authorization Code + PKCE S256 | Frontend. Refresh tokens de uso único (rotação) |
| `via-media-app` | público, Authorization Code + PKCE S256 | App (Capacitor). Redirecionamentos `https://localhost/*` e `capacitor://localhost/*` |
| `via-media-swagger` | público, PKCE, sem refresh tokens | Swagger UI em `dev` (`/swagger-ui.html`) |
| `via-media-api` | confidencial, só service account | A API gere pessoas no Keycloak (criar, desativar, terminar sessões, repor TOTP) |

Tokens de acesso duram 5 minutos; sessões expiram após 30 minutos de inatividade ou 10 horas.

### Antes de produção

- HTTPS em tudo e `KC_REALM_SSL_REQUIRED=all`; `KC_HOSTNAME` com o domínio público do Keycloak e
  `KEYCLOAK_ISSUER_URI` igual ao emissor público.
- SMTP real (`KC_SMTP_*`) com SPF/DKIM; tirar o Mailpit.
- Segredos fortes e únicos num cofre (não no `.env`); rodar `KEYCLOAK_API_CLIENT_SECRET` periodicamente.
- `via-media.bootstrap.enabled=false` depois do primeiro arranque; Swagger desligado (já é o padrão fora
  de `dev`).
- Porta de gestão do Keycloak (9000) e a consola `/admin` fora da internet pública.
- `CORS_ALLOWED_ORIGINS` só com o domínio do frontend.

## Organização

Monólito modular. Cada módulo em `com.br.backend.viamedia` segue a mesma estrutura:

```
<módulo>/entity            entidades JPA (agregados)
<módulo>/vo                value objects imutáveis (records @Embeddable)
<módulo>/enums             enumerações do domínio
<módulo>/dto               DTOs das consultas (@Data) e records de pedidos/respostas da API
<módulo>/repository        XRepository (Spring Data JPA), XCustomRepository e XRepositoryImpl
<módulo>/service           casos de uso
<módulo>/controller        API REST
```

**Repositórios:** cada `XRepository` estende `JpaRepository` (escrita pelas entidades, com validações e
auditoria) e `XCustomRepository`, implementado por `XRepositoryImpl` no mesmo pacote, que o Spring Data
liga automaticamente. Cada método de consulta segue a mesma ordem:

1. **Valores fixos como variáveis** com nome que diz exatamente o que representam
   (`tipoOrganizacaoPlataforma`, `apenasPlataformaMaisAntiga`, `caractereEscapeLike`...). Nenhum valor
   fixo fica escrito no SQL.
2. **`MapSqlParameterSource params`** com esses valores e os argumentos do método.
3. **SQL nativo num text block** (`""" ... """`), com cada coluna seguida do alias com o nome da
   propriedade do DTO (`usr.organization_id organizationId`).
4. **`namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(XDto.class))`**: o
   `BeanPropertyRowMapper` preenche o DTO (`@Data`) pelos aliases e converte texto em enum, listas
   separadas por vírgula em `List<Enum>` e `timestamptz` em `Instant`.

O `commons` tem ainda `entity` (bases das entidades), `validation` (`DomainGuard`), `exception`
e `web` (erros RFC 9457, id de correlação); o `audit`
tem `config` e `context` (auditoria automática); o `security` tem a configuração do resource server, as
validações do token, a autorização por conta e o cliente da Admin API do Keycloak.

| Módulo | O que guarda |
|---|---|
| `commons` | Base das entidades (UUID v7, datas, versão), `DomainGuard`, contratos dos enums, value objects partilhados (NIF, IBAN, e-mail, dinheiro, matrícula, datas, coordenadas, `FileReference`), consultas nativas, erros da API e id de correlação |
| `security` | Validação dos tokens do Keycloak, autorização (segundo fator, conta bloqueada, níveis de acesso), step-up, integração com a Admin API do Keycloak |
| `storage` | Ficheiros na nuvem: fornecedor (Cloudflare R2 / Google Cloud Storage), bucket, chave, link e metadados |
| `plan` | Planos, cobranças às empresas de publicidade, regras de preço |
| `organization` | Contas (Via Media, agências, anunciantes, frotas, independentes, instaladores), IBAN, reputação |
| `identity` | Pessoas, níveis de acesso, cargos da equipa, convites, funil de registo |
| `fleet` | Veículos, catálogo de modelos, convites e ligações de frota, conversões, repasses |
| `document` | Documentos com verificação automática e revisão manual |
| `campaign` | Campanhas, zonas, contrato, ofertas, veículos alocados, convites, desistências, incidentes |
| `installation` | Dispositivos de captura, nonces, fotografias assinadas, danos |
| `tracking` | Consentimento GPS, pontos, quilómetros por dia e por concelho, última posição |
| `payment` | Recibos, valores a receber, lotes SEPA, problemas de pagamento, lembretes |
| `moderation` | Alertas, bloqueios e recursos |
| `notification` | Notificações, entregas por e-mail/push, dispositivos |
| `audit` | Histórico automático de alterações de todas as tabelas, auditoria de negócio encadeada por hash, eventos, idempotência, tarefas |

### Cadastro de empresa (T-00.02)

Agência, marca com contrato direto (agência com `directBrand`) ou frota criam a conta sozinhas, sem token:

- `GET /api/v1/plans`: planos que se podem escolher, com as funções de cada um.
- `POST /api/v1/signup/track`: funil anónimo (começar e erros); a conclusão é feita pelo próprio cadastro.
- `POST /api/v1/signup`: confere NIF (dígito de controlo, um por tipo de conta), e-mails livres, plano ativo e
  aceite dos termos (erros por campo em `fields`); cria o responsável no Keycloak sem senha; grava a conta
  `PENDING`, o responsável e o aceite dos termos com as versões de `via-media.legal`; envia o e-mail para
  confirmar o e-mail e definir a senha; publica `OrganizationSignedUpEvent` para os avisos à Operações (RNF-09).

A API nunca recebe a senha. Collection: `Docs/postman/via-media-cadastro-empresa.postman_collection.json`.

**Proteção das rotas públicas.**
- **Limite por IP:** 5 cadastros e 60 passos do funil por hora. Acima disso, `429 too_many_requests` com `Retry-After`. Configura-se em `via-media.rate-limit` (`RATE_LIMIT_*`). As contagens ficam em memória, em cada instância da API.
- **Atrás de um proxy:** use `FORWARD_HEADERS_STRATEGY=native`, para a API ver o IP real do cliente.
- **Anti-bot (Cloudflare Turnstile):** desligado por omissão. Para o ligar, use `TURNSTILE_ENABLED=true` com a chave secreta em `TURNSTILE_SECRET_KEY`. O front envia o token em `captchaToken`; um token recusado dá `422` em `fields.captchaToken`.

### Registo por convite (T-00.04)

Sem token: o token do link é a prova do convite. Cada link é de um só uso; um link inexistente dá `404`, e um link
expirado, usado ou cancelado dá `409` com `code` `invitation_expired`, `invitation_used` ou `invitation_cancelled`.

- `GET /api/v1/invitations/{token}` e `POST /api/v1/invitations/{token}/accept`: o motorista convidado pela frota
  regista-se como `FLEET_DRIVER` dessa frota. Com carro próprio, o IBAN fica `PENDING` para a frota validar; o
  comprovativo envia-se depois de entrar.
- `GET /api/v1/account-invites/{token}` e `POST /api/v1/account-invites/{token}/accept`: a conta criada pela Via
  Media nasce `APPROVED` com o responsável; a equipa entra na conta da Via Media com os acessos do convite; o
  instalador fica ligado à empresa de publicidade que o convidou.

A API nunca recebe a senha: no fim, o Keycloak envia o e-mail para confirmar o e-mail e definir a senha. Os avisos
saem como `FleetDriverJoinedEvent` e `AccountActivatedEvent` (RNF-09). Os convites ainda não são criados pela API
(T-05.03 e administração): para testar, use `Docs/postman/convites-dev.sql` e a collection
`Docs/postman/via-media-convites.postman_collection.json`.

### Cadastro do motorista independente (T-00.03)

- `POST /api/v1/signup/independent` (sem token, com o mesmo limite por IP e anti-bot do cadastro de empresa): cria a
  conta `INDEPENDENT` por validar, o motorista `INDEPENDENT_DRIVER`, o IBAN pendente e o primeiro veículo
  `PENDING_DOCS`. Só NIF de pessoa (começa por 1, 2 ou 3) e carros até 8 anos; qualquer carro serve, não só TVDE. Sem
  senha: o Keycloak envia o e-mail para a definir.
- Depois de entrar: `POST /api/v1/organizations/current/iban-proof` liga o comprovativo bancário ao IBAN pendente, e
  `POST /api/v1/documents` recebe o Cartão de Cidadão e o certificado de matrícula (frente e verso). Os ficheiros são
  os enviados pela própria pessoa com `POST /api/v1/files/uploads`.
- `GET /api/v1/vehicle-catalog/body-types` (sem token): tipos de carroçaria; o veículo guarda o código (`SEDAN`…).
- `GET /api/v1/vehicle-catalog` (sem token): marcas e modelos aceites, com as categorias de campanha. A lista é uma
  cópia da lista pública da Uber para Lisboa (01/11/2026), carregada pela `V19`.
- Marca ou modelo fora da lista: `POST /api/v1/vehicle-requests` (frota ou independente; no cadastro, o pedido nasce
  sozinho). A Via Media decide em `POST /api/v1/admin/vehicle-requests/{id}/decision`; ao incluir, o modelo entra no
  catálogo e os veículos desse modelo recebem as categorias.

Collection: `Docs/postman/via-media-motorista-independente.postman_collection.json`.

### Estado da conta (T-00.05)

- `GET /api/v1/me` traz também o estado da conta:
  - `approval`: `PENDING`, `APPROVED` ou `REJECTED`;
  - `approvalNote`: o motivo, só quando a conta foi recusada;
  - `statusReason`: o motivo do bloqueio;
  - `termsAcceptanceRequired`: se a pessoa ainda não aceitou as versões em vigor de `via-media.legal`.
- `GET /api/v1/me/account-status`: a validação da conta e o que falta enviar, com o motivo quando o último envio foi recusado:
  - o IBAN ou o seu comprovativo (frota e independente);
  - a certidão permanente e o documento do gerente (agência, marca e frota);
  - o Cartão de Cidadão (independente);
  - o certificado de matrícula de cada veículo.
- `POST /api/v1/organizations/current/resubmission`: a conta recusada volta a `PENDING` para nova análise e publica `AccountResubmittedEvent` (RNF-09). Só o responsável da conta pode fazê-lo (`AGENCY_ADMIN`, `FLEET_MANAGER`, `INDEPENDENT_DRIVER`, `ADVERTISER_USER`).
- `GET /api/v1/me/blocked-account` e `POST /api/v1/me/account-alerts/{id}/seen`: a página da conta bloqueada, que só consulta, e o registo de que a pessoa viu o aviso. Os avisos de outra pessoa dão `404`.
- `POST /api/v1/me/terms-acceptance` (`{ "acceptedTerms": true }`): aceita as versões em vigor dos termos; repetir não grava outro registo.
- A conta suspensa recebe `401 account_suspended` com o motivo no `detail`.

Collection: `Docs/postman/via-media-estado-da-conta.postman_collection.json`.

### Alertas e recursos (T-01.04)

- `GET /api/v1/me/account-alerts`: os alertas e bloqueios da pessoa autenticada, do mais recente para o mais antigo (motivo, mensagem, prazo, quando os viu, se estão em vigor e o recurso).
- `POST /api/v1/me/account-alerts/{id}/seen`: regista quando a pessoa abriu o aviso (prova de que o viu); repetir não muda a data.
- `POST /api/v1/me/account-alerts/{id}/appeal` (`{ "text": "..." }`, 20 a 2000 caracteres): envia o recurso, que fica `PENDING`; o aviso fica também marcado como visto.
  - Um só recurso por alerta e só enquanto o alerta está em vigor: senão `422 domain_rule_violation`.
  - Texto curto ou vazio: `400 invalid_request` com `fields.text`.
- Os três respondem também a quem tem a conta bloqueada (estão em `/api/v1/me`). Os avisos de outra pessoa dão `404`.
- A decisão do recurso pela Via Media (aceitar encerra o alerta) fica para T-08.12. Os anexos do recurso ainda não existem.

Collection: `Docs/postman/via-media-alertas-e-recursos.postman_collection.json` (dados em `alertas-e-recursos-dev.sql`).

### O meu perfil e segurança (T-01.01)

- `PUT /api/v1/me/contact` (`{ "name", "phone" }`): o nome (até 150) e o telefone com o indicativo e 9 a 12 algarismos
  (`+351 912345678`). O nome muda também no Keycloak. Devolve o perfil, como o `GET /api/v1/me`.
- **E-mail:** muda no Keycloak, com a confirmação no novo endereço. O front abre o login com `kc_action=UPDATE_EMAIL`. No
  primeiro pedido com um token que traga o novo e-mail confirmado (`email_verified`), a conta da Via Media passa a
  usá-lo. No `compose.yaml`, o Keycloak arranca com `KC_FEATURES: update-email`, e o realm tem a ação «Update Email»
  ligada.
- **Segundo fator:** `GET/PUT /api/v1/me/security/mfa`. Para a equipa da Via Media, desligar dá `422` mesmo sem login
  recente; para os outros, sem login com o código há menos de 5 min dá `401 step_up_required`.
- `GET/PUT /api/v1/me/notification-preferences`: só `NEW_CAMPAIGNS` e `MARKETING` se podem desligar
  (`{ "newCampaigns", "marketing" }`). O `ProfileService.wantsNotification` diz aos avisos (RNF-09) se seguem.
- `GET /api/v1/me/data-export`: ficheiro JSON com o perfil, os veículos, as campanhas, os pagamentos e os consentimentos.
- `POST /api/v1/me/account-closure` (`{ "confirmed": true }`):
  - é recusado (`422`) com campanhas em curso ou pagamentos pendentes;
  - anonimiza a pessoa e, no motorista independente, também a conta;
  - mantém o NIF, o IBAN da conta e os pagamentos (dados fiscais, 10 anos);
  - apaga a identidade no Keycloak e publica `AccountClosedEvent`.

  Quando a pessoa é a última da organização, contam também as campanhas e os pagamentos da organização.

Collection: `Docs/postman/via-media-perfil-e-seguranca.postman_collection.json`.

### Pessoas da minha empresa (T-01.06)

Só `AGENCY_ADMIN` e `FLEET_MANAGER`; a empresa vem sempre da sessão.

- `GET /api/v1/organizations/current/members`: as pessoas da empresa com `roles`, `status` e `lastLoginAt` (vazio
  enquanto a pessoa convidada ainda não entrou). Os motoristas e as contas encerradas não aparecem.
- `POST /api/v1/organizations/current/members` (`{ "name", "email", "role" }`): a agência convida `AGENCY_ADMIN` ou
  `AGENCY_USER`; a frota convida `FLEET_MANAGER`. Outro nível dá `422`; e-mail já usado dá `409`. A pessoa é criada
  na mesma empresa e o Keycloak envia-lhe o e-mail para confirmar o endereço e definir a senha. Devolve `201` com o `id`.
- `POST /api/v1/organizations/current/members/{id}/deactivate`: suspende a pessoa e termina as sessões (`204`). A
  própria conta e o último administrador dão `422`; uma pessoa de outra empresa dá `404`.

Collection: `Docs/postman/via-media-pessoas-da-empresa.postman_collection.json`.


### Central de notificações (T-01.02)

- `GET /api/v1/notifications?unreadOnly=false&page=0&size=20` (até 100 por página): as notificações da pessoa
  autenticada, mais recentes primeiro. A resposta traz `unread` (total de não lidas, para o sino, independente da página
  e do filtro) e a página (`content`, `page`, `size`, `totalElements`, `totalPages`). Cada notificação tem `id`, `at`,
  `title`, `body`, `link` e `read`.
- `POST /api/v1/notifications/{id}/read`: marca uma como lida (`204`, repetir não muda nada). A de outra pessoa dá `404`.
- `POST /api/v1/notifications/read-all`: marca todas como lidas (`204`).
- Uma conta bloqueada também marca as suas como lidas; o segundo fator é exigido como no resto da API.
- **Disparo (RNF-09):** os outros módulos chamam `NotificationService.notify(userId, topic, title, body, link)`. Não grava
  os tópicos que a pessoa desligou (`NEW_CAMPAIGNS`, `MARKETING`) e põe na fila `notification_delivery` a entrega push
  quando a pessoa tem um `push_device`. O `link` tem de ser um caminho da aplicação (`/...`); a migration `V21` protege-o
  também no banco. O envio real (FCM/APNs e e-mail) ainda não existe.

Collection: `Docs/postman/via-media-notificacoes.postman_collection.json` (dados: `Docs/postman/notificacoes-dev.sql`).

### Problemas com pagamentos (T-01.03)

Conversa sobre um pagamento entre quem recebe (`REPORTER`) e quem paga (`PAYER`), com a Via Media (`PLATFORM`) quando
lhe pedem ajuda. Vale para os recibos dos participantes (`PAYOUT`), os pagamentos entre empresas (`RECEIVABLE`) e os
repasses da frota ao motorista (`REPASSE`); o `{id}` das rotas é o id do pagamento.

- `GET /api/v1/payment-issues?resolved=&kind=&page=0&size=20` (até 100): os problemas que a pessoa pode ver, por
  resolver primeiro e depois pela última mensagem. Cada linha traz o pagamento (`kind`, `id`, `campaignTitle`, `title`,
  `amount`), as partes (`receiverName`, `payerName`), `me`, `platformIsParty`, `status`, `targetStatus`, o motivo e quem
  abriu, escalou e resolveu.
- `GET /api/v1/payment-issues/{kind}/{id}`: o problema mais recente do pagamento, com as `messages`.
- `POST /api/v1/payment-issues` (`kind`, `id`, `reason`, `note`): `201`. Quem recebe abre com `NOT_RECEIVED`,
  `WRONG_AMOUNT` ou `OTHER` (com descrição) depois de o pagamento ser feito (ou declarado pago); quem paga só abre por
  `RECEIPT_REJECTED` num recibo recusado. Um problema por resolver por pagamento (`409`).
- `POST .../{kind}/{id}/messages` (`text` até 2000, `fileId` opcional, enviado antes em `/api/v1/files/uploads`): a
  resposta da outra parte passa o problema de `OPEN` a `ANSWERED`. Quem vê o problema lê o anexo em
  `GET /api/v1/files/{fileId}` e `/download-url`, também depois de resolvido; os outros recebem `404`.
- `POST .../{kind}/{id}/escalate` (`note` opcional): só as partes, uma vez, e não quando a Via Media já é parte
  (`409`). Fica `ESCALATED` e passa a aparecer ao `PLATFORM_FINANCE` e ao `PLATFORM_ADMIN` (T-08.12).
- `POST .../{kind}/{id}/resolve` (`note`): as partes ou a Via Media (que tem de escrever a nota). Fica `RESOLVED`.
- Cada passo avisa as outras pessoas da conversa (`NotificationService.notify`, tópico `PAYMENTS`) com o link
  `/<área>/problems/{kind}/{id}`. Quem não é parte do pagamento recebe `404`; papéis sem acesso (instalador,
  operações) recebem `403`. Estados com `LifecycleEnum`: `OPEN → ANSWERED → ESCALATED → RESOLVED`.

Collection: `Docs/postman/via-media-problemas-pagamentos.postman_collection.json` (dados:
`Docs/postman/problemas-pagamentos-dev.sql`).

### Dados da empresa, documentos e IBAN (T-01.05)

- `GET /api/v1/organizations/current/company` (`AGENCY_ADMIN`, `FLEET_MANAGER`, `ADVERTISER_USER`): os dados do cadastro,
  o estado da validação (`approvalNote` só na recusada), o IBAN validado mascarado (`PT•••• 0154`) e o pedido de IBAN
  mais recente (`ibanRequest`: `status`, `note`, `proofSent`, `requestedAt`).
- `PUT /api/v1/organizations/current/company` (mesmos papéis): nome, e-mail (único entre as contas), morada, código
  postal, distrito, concelho e responsável. O NIF não muda por aqui (dado fiscal). Devolve os dados, como o `GET`.
- `POST /api/v1/organizations/current/iban-requests` (`FLEET_MANAGER`, `{ "iban", "proofFileId" }`): IBAN novo com o
  comprovativo bancário. O dígito de controlo errado dá `422` em `fields.iban`; com um pedido por validar dá `409`. O
  IBAN da conta só muda quando a Via Media aprova o pedido (T-08.02): até lá, os pagamentos usam o validado.
- `POST /api/v1/documents` aceita também `COMPANY_CERTIFICATE` e `MANAGER_ID` da agência, da marca e da frota (titular
  `ORGANIZATION`). O verso (`backFileId`) só é obrigatório no Cartão de Cidadão e no certificado de matrícula. Com um
  documento do mesmo tipo por validar dá `409`; o recusado volta a enviar-se.
- `GET /api/v1/documents?ownerType=&ownerId=` (`AGENCY_ADMIN`, `FLEET_MANAGER`, `ADVERTISER_USER`,
  `INDEPENDENT_DRIVER`): os documentos da conta, do mais recente para o mais antigo, com o estado, o motivo da recusa
  (`reviewNote`) e os ficheiros da frente e do verso.
- As escritas ficam em `/organizations/current` (e não em `/me`), para respeitarem a conta bloqueada e o segundo fator.

Collection: `Docs/postman/via-media-dados-da-empresa.postman_collection.json` (SQL: `documentos-da-empresa-dev.sql`).

### Formulário da campanha (T-02.02)

Todos os pedidos são de `AGENCY_ADMIN` ou `AGENCY_USER`; a conta vem da sessão e a campanha de outra conta dá `404`.

- `POST /api/v1/pricing/quote`: sugestão de preço com as regras em vigor (`pricing_rule_set`): base da categoria ×
  fator da cidade × fator dos locais × fator do tamanho × meses × (1 − desconto), arredondado a múltiplos de 5 €. Com
  várias categorias vale a mais cara; com vários distritos, o maior fator. Meses = dias / 30 arredondado (mínimo 1).
  A gestão da Via Media é o preço do plano da conta × carros × meses (sem plano, a percentagem das regras).
- `POST /api/v1/campaigns`: cria o rascunho (`DRAFT`, `201` com `Location`). As vagas são a soma das zonas; o
  `amountPerVehicle` é o valor por mês × meses; quem paga (`paymentBy`) vem do pacote da conta; o orçamento fica em
  `quote`. Os padrões da empresa (remoção pelo instalador, condições, prazo de reclamação e política de danos) valem
  quando o pedido não os traz.
- `PUT /api/v1/campaigns/{id}`: edita o rascunho com a `version` atual (antiga: `409`). Publicada: `422`.
- `GET /api/v1/campaigns/{id}`: a campanha, com o orçamento e, depois de publicada, o plano e o `snapshot`.
- `POST /api/v1/campaigns/{id}/publish`: só conta validada e com plano. Congela o plano (`planName`,
  `planFeePerVehicle`, `noShowChecks`), grava os termos em `campaign_contract` (versão 1) com o SHA-256 do JSON
  canónico (chaves por ordem alfabética, sem espaços) e abre as inscrições (`OPEN`). A V22 impede qualquer `UPDATE`
  em `campaign_contract`.
- Regras (422 com `fields`, todas de uma vez): marca entre os clientes da agência (a marca direta é a própria conta),
  início não no passado, fim depois do início, instalação até ao início, remoção no fim ou depois, sem a função
  «Categorias» só Standard, interior com os itens, zonas da lista de distritos e concelhos, sem zonas repetidas e
  concelhos excluídos só num distrito inteiro.
- Falta: a divulgação às contas elegíveis ao publicar (PA-02).

Collection: `Docs/postman/via-media-formulario-da-campanha.postman_collection.json` (SQL: `formulario-da-campanha-dev.sql`).

### Lista de campanhas (T-02.01)

- `GET /api/v1/campaigns?status=&advertiserOrgId=&from=&to=&q=&page=0&size=20` (`AGENCY_ADMIN`, `AGENCY_USER`; até
  100 por página): as campanhas da conta da sessão, da mais recente para a mais antiga, em `PageResponse` (`content`,
  `page`, `size`, `totalElements`, `totalPages`). Cada linha traz `id`, `advertiserOrgId`, `advertiserName`, `title`,
  `logoUrl`, `brandColor`, `startsOn`, `endsOn`, `status`, `vehiclesRequired`, `vehiclesConfirmed` (vagas reservadas),
  `monthlyAmount`, `createdAt` e `publishedAt`.
- Filtros, todos na consulta SQL: `status` repete-se para vários estados (o front junta-os nos grupos «Abertas»,
  «Ativas», …); `advertiserOrgId` é a marca cliente; `from`/`to` (`AAAA-MM-DD`) devolvem as campanhas que tocam o
  período; `q` procura no título e no nome da marca, sem distinguir maiúsculas.
- Erros: `to` antes de `from` dá `422` com `fields.to`; `page` negativa, `size` fora de 1–100 ou `q` com mais de 100
  caracteres dão `400 invalid_request` com `fields`; um `status` desconhecido dá `400`. Papéis fora da agência: `403`.

Collection: `Docs/postman/via-media-lista-de-campanhas.postman_collection.json` (SQL: `lista-de-campanhas-dev.sql`, que
cria duas marcas e cinco campanhas `[Postman]` com resultados conhecidos para cada filtro).

### Painel da campanha (T-02.03)

Rotas de `AGENCY_ADMIN` e `AGENCY_USER`; a campanha de outra conta responde `404`. Nenhuma resposta traz o nome, o
contacto ou o id do motorista (o beneficiário independente de um recibo aparece como «Motorista independente»).

- `GET /api/v1/campaigns/{id}/dashboard`: a campanha (`CampaignDto`, com o contrato), `slots` (contratadas,
  reservadas, confirmadas, instaladas, ativas, por instalar, faltas, libertadas), `zones` (as mesmas contagens por
  zona), `participation` (`notified` fica `null` até a PA-02, `offered`, `accepted`, `assigned`), `confirmation`
  (matrículas sem resposta e vagas por preencher), `kmTotal`/`kmByDay`/`kmByPlate`, `daysTotal`/`daysRemaining`,
  `damages` (com link temporário da foto), `incidents` (sem a descrição), `events` (últimos 50 de `domain_event`) e
  `receipts`. Sem a função `KM_TRACKING` no plano da conta: `kmTracking=false`, km a zero e o aviso em
  `kmTrackingNotice`.
- `GET /api/v1/campaigns/{id}/vehicles?status=&plate=`: os carros (matrícula, modelo, categoria, zona, estado,
  marcação, confirmação, km, `openIncident`).
- `GET /api/v1/campaigns/{id}/photos?plate=`: fotos de instalação e remoção da matrícula com link temporário, sem GPS
  nem quem tirou.
- `GET /api/v1/campaigns/{id}/positions`: última posição aceite de cada carro `ACTIVE` com pelo menos 1 hora; sem a
  função Quilómetros dá `422`.
- `GET /api/v1/campaigns/{id}/receipts/archive`: ZIP com os recibos enviados (`recibo-<prestação>-<ref>.<ext>`);
  sem recibos dá `422`.
- `POST /api/v1/campaigns/{id}/vehicles/{campaignVehicleId}/release`: retira um carro `AWAITING_CONFIRMATION`
  (resposta `NO_RESPONSE`, carro `RELEASED`), reabre a vaga (`FILLED` volta a `OPEN`), regista o evento e avisa o
  gestor da frota ou o independente. Outro estado dá `422`.
- `POST /api/v1/campaigns/{id}/cancel` com `{"reason": "..."}` (obrigatório, até 500): de `DRAFT` até `INSTALLING`
  (este só sem carros instalados). Liberta todas as reservas, fecha as inscrições, guarda o motivo (`cancel_reason`,
  V23), regista o evento e avisa os participantes. `ACTIVE` ou depois, ou já cancelada, dá `422`. Não há cobrança do
  plano (só começa com a campanha ativa).

Collection: `Docs/postman/via-media-painel-da-campanha.postman_collection.json` (SQL: `painel-da-campanha-dev.sql`, que
cria duas campanhas `[Postman] Painel` com carros, km, GPS e um incidente, porque a reserva do T-04.02 ainda não
existe).

### Relatório final (T-02.04)

`GET /api/v1/campaigns/{id}/report` para `AGENCY_ADMIN`/`AGENCY_USER` da agência dona e `ADVERTISER_USER` da marca
anunciante da campanha (`campaign.advertiser_org_id`); outra conta responde `404`, outro papel `403`.

- Só existe com pelo menos um carro instalado e todos os carros num estado final (`COMPLETED`, `RELEASED`, `NO_SHOW`,
  `REJECTED_DAMAGE`); um carro ainda reservado, instalado, ativo, em incidente ou `REMOVED` dá `422`.
- Resposta: `campaign` (título, marca, agência, estado, datas, categorias, locais, zonas e, só para a agência,
  `monthlyAmount`), `whiteLabel` (logótipo com link temporário e cores da agência), `slots` (contratados, instalados,
  concluídos, no-shows), `campaignDays`, `kmTotal`, `vehicles` (matrícula, categoria, zona, estado, instalação, remoção,
  km e fotos de fim de instalação com link temporário), `municipalities` (km somados e matrículas por concelho),
  `noShows` (matrículas), `incidents` (sem descrição) e `generatedAt`.
- Nunca traz frota nem motorista. Sem a função `KM_TRACKING` no plano da agência: `kmTracking=false`, km a zero, sem
  concelhos e o aviso em `kmTrackingNotice`. O PDF é a impressão do navegador, no front.

Collection: `Docs/postman/via-media-relatorio-final.postman_collection.json` (SQL: `relatorio-final-dev.sql`, que cria
uma campanha concluída e outra em remoção `[Postman] Relatório`).

### Clientes (marcas) da agência (T-02.05)

Só `AGENCY_ADMIN` e `AGENCY_USER`; a agência vem sempre da sessão. Uma marca de outra agência responde `404`.

- `GET /api/v1/agency/clients?q=&approval=&page=0&size=20`: página (`content`, `page`, `size`, `totalElements`,
  `totalPages`) das marcas da agência, ordenadas pelo nome. `q` procura no nome, NIF ou e-mail; `approval` filtra
  pelo estado da validação. Cada marca traz a morada, o contacto, `approval` (com `approvalNote` só quando recusada) e
  `campaigns` (quantas campanhas a agência tem para ela).
- `POST /api/v1/agency/clients` (`{ "name", "nif", "email", "address", "postalCode", "district", "municipality",
  "managerName", "managerPhone" }`, só os três primeiros obrigatórios; a morada vem completa ou não vem): cria a marca
  **por validar** (`PENDING`, entra na fila da Via Media de T-08.02) e o utilizador `ADVERTISER_USER` com o e-mail da
  marca, que recebe do Keycloak o e-mail para confirmar o endereço e definir a senha. A agência pode já criar
  campanhas para ela. NIF repetido na agência ou e-mail já usado dão `422` com `fields`. Devolve `201` com a marca.
  Publica `ClientBrandRegisteredEvent` (ponto de disparo do aviso à Operações, RNF-09). Uma marca direta dá `422`.
- `PUT /api/v1/agency/clients/{id}` (o mesmo corpo): corrige o nome, a morada e o contacto. O NIF e o e-mail não
  mudam (`422` com o campo).

O utilizador da marca entra, mas `GET /api/v1/me` traz `approval: PENDING` até a Via Media validar (aviso de T-00.05).

Collection: `Docs/postman/via-media-clientes-da-agencia.postman_collection.json`.
### Instaladores da agência (T-02.06)

Só `AGENCY_ADMIN` e `AGENCY_USER`; a agência vem sempre da sessão. O instalador nunca se regista sozinho; o pagamento
dele é feito pela agência fora da plataforma (❓ P7, padrão).

- `GET /api/v1/agency/installers`: `{ linked, invites }`: as empresas instaladoras que trabalham com a agência (com
  `users`, os nomes das pessoas de cada uma), por ordem do nome, e os convites ainda por aceitar e dentro da validade.
- `GET /api/v1/agency/installers/lookup?nif=`: `{ id, name, linked }` do instalador com este NIF; `404` se não
  existe; NIF inválido dá `422` com `fields.nif`.
- `POST /api/v1/agency/installers` (`{ "nif", "companyName", "name", "email", "phone" }`): exige a função
  `INSTALLERS` no plano (senão `422`). Se o instalador já existe, basta o NIF: fica ligado também a esta agência
  (`201` com `linked`; `409` se já estava; publica `InstallerLinkedEvent`). Senão cria o convite `INSTALLER` válido 7
  dias (`201` com `invite` e `activationPath` = `/ativar/{token}`, que só aparece nesta resposta; publica
  `InstallerInvitedEvent`). Ao aceitar em `POST /api/v1/account-invites/{token}/accept` (T-00.04) a empresa nasce
  aprovada e ligada à agência.
- `DELETE /api/v1/agency/installers/{id}`: remove a ligação (`204`); um instalador que não trabalha com a agência dá
  `404`. A empresa instaladora e as outras ligações ficam.

O e-mail com o link do convite ainda não é enviado (RNF-09): a agência partilha o `activationPath`.

Collection: `Docs/postman/via-media-instaladores-da-agencia.postman_collection.json`.

### Inventário potencial (T-02.07)

Só `AGENCY_ADMIN` e `AGENCY_USER`. Só agregados de toda a rede: nunca matrículas, motoristas nem contas.

- `GET /api/v1/inventory?district=&category=`: `[{ district, municipality, category, count }]`, os carros `ACTIVE`
  de contas aprovadas por distrito, concelho e categoria (um carro conta em cada categoria que faz), ordenados por
  distrito, concelho e categoria. Filtros opcionais: `district` (nome exato) e `category` (`STANDARD`, `GREEN`,
  `PLUS`, `PREMIUM`; outro valor dá `400 invalid_request`).
- `GET /api/v1/inventory/km-average`: `[{ district, municipality, category, km, participations }]`, os km somados das
  participações com km registados (`campaign_vehicle_km_daily`), agrupados pelo distrito e concelho de origem do
  carro e pela categoria da participação. A média por participação é `km / participations`.

Collection: `Docs/postman/via-media-inventario-potencial.postman_collection.json` (dados: `inventario-potencial-dev.sql`).

### Painel geral da agência (T-02.08)

`GET /api/v1/agency/overview`, só `AGENCY_ADMIN` e `AGENCY_USER`; conta só as campanhas da agência da sessão.

- `noShowRate`: percentagem (uma casa) de carros `NO_SHOW` entre os que tinham de aparecer na instalação (os que
  faltaram mais os instalados ou recusados por danos); `0` sem nenhum.
- `avgFillHours`: média, em horas, de `published_at` a `filled_at` das campanhas preenchidas; `null` sem nenhuma.
- `activeVehicles`: participações `ACTIVE`. `kmTotal`: soma de `km_total`, arredondada; a zero, com
  `kmTracking=false`, sem a função `KM_TRACKING` no plano.
- `attention`: campanhas `PUBLISHED`, `OPEN`, `FILLED`, `INSTALLING` ou `ACTIVE` com vagas por preencher
  (`openSlots`), carros sem resposta à confirmação (`unanswered`, em `AWAITING_CONFIRMATION`) ou incidentes abertos
  (`openIncidents`), por ordem da data de início. Cada uma traz `id`, `title`, `advertiserName`, `status` e `startsOn`.

Collection: `Docs/postman/via-media-painel-geral-da-agencia.postman_collection.json`.

### Pagamentos a receber da marca (T-02.09)

O dinheiro não passa pela plataforma: é só registo. Ao publicar uma campanha para uma marca cliente (agência que não é
a própria marca), nasce um `receivable` `BRAND_TO_AGENCY` com valor 0 (por indicar) e a data da instalação. A
migration `V24__brand_receivables.sql` cria-o nas campanhas já publicadas. Tudo só para `AGENCY_ADMIN` e só das
campanhas da agência da sessão; um pagamento de outra conta responde 404.

- `GET /api/v1/agency/payments`: `toReceive` (da marca à agência), `toPlatform` (da agência à Via Media), `direct`,
  `planCharges` (os dois da T-02.10) e `campaigns` (`receiveDone` quando tudo o que a marca deve está pago; `payDone`
  na T-02.10). Por pagar primeiro, depois por data.
- `PUT /api/v1/agency/receivables/{id}` com `{ "amount": 1500.50, "dueOn": "2027-01-15" }`: valor (> 0) e data
  combinados; o estado fica `PENDING`, ou `OVERDUE` se a data já passou; os utilizadores da marca são avisados. Já pago:
  422.
- `POST /api/v1/agency/receivables/{id}/mark-paid`: a agência confirma que recebeu (`PAID`, `paidAt`); repetir devolve o
  mesmo; sem valor indicado: 422.
- `ReceivableOverdueJob` (`via-media.receivables.overdue-cron`, por omissão 00:15 de Lisboa) passa a `OVERDUE` os
  pagamentos com valor e por pagar cuja data já passou (PA-08). Desliga-se com `via-media.receivables.enabled=false`.
- Campanha cancelada: o pagamento por pagar deixa de contar. Sai da lista (editar ou marcar dá 404), não passa a
  `OVERDUE` e não impede o encerramento da conta da marca nem da agência. O já pago fica na lista como histórico.

Collection: `Docs/postman/via-media-pagamentos-a-receber-da-marca.postman_collection.json`.

### Pagamentos a receber das frotas e dos independentes (T-04.04)

Só `FLEET_MANAGER` e `INDEPENDENT_DRIVER`; a conta vem da sessão e só vê os seus pedidos, carros e campanhas.

- **Prestações (PA-05):** saem do plano da campanha e calculam-se na hora. Pagamento único: uma prestação, na
  `payment_date`, pelo período da campanha. Mensal: uma por mês da campanha (`PricingService.months`), no dia
  `payment_day` do mês seguinte (sem passar do último dia do mês). Valor por carro sem IVA: `amount_per_vehicle`
  (único) ou `monthly_amount` (mensal). Frota: fatura-recibo com IVA a 23% e um só pedido para todos os carros.
  Independente: recibo verde com 23%, ou sem IVA se `vat_regime = EXEMPT`. Sem retenção na fonte (❓ P2/P9).
- **Carros que contam:** `INSTALLED`, `ACTIVE`, `REMOVED`, `COMPLETED` e `INCIDENT`.
- `GET /api/v1/payout-requests`: os pedidos, com `lines`, `history` (por ordem cronológica; estados gravados no mesmo
  instante saem pela ordem do ciclo de vida), `invoice` (`docType` `FREELANCE_RECEIPT` ou
  `INVOICE_RECEIPT`) e `paidProofName`.
- `GET /api/v1/payout-requests/eligibility`: por campanha com carros, a próxima prestação (`installment`,
  `nextAllowedAt`, `estimatedAmount`, `vatAmount`, `lines`) e `eligible` com os `reasons`. Uma campanha concluída
  sem nada por pedir sai da lista.
- `GET /api/v1/payout-requests/campaigns`: as campanhas em que recebe (`receiveDone` quando pediu e recebeu tudo).
- `POST /api/v1/payout-requests` com `{ "campaignId", "invoiceFileId", "invoiceNumber" }`: pede a próxima prestação
  com o recibo já enviado (`POST /api/v1/files/uploads`). Recusa com `422` e o motivo: nenhum carro instalado,
  campanha não ativa (tem de estar `ACTIVE`, `REMOVING` ou `COMPLETED`), IBAN por validar ou data ainda por chegar.
  O mesmo `invoiceFileId` devolve o pedido já feito, sem duplicar. Se o recibo foi recusado (o pedido volta a
  `AWAITING_INVOICE`), o novo recibo vai para o mesmo pedido, com o valor e os carros do pedido original (um carro
  instalado entretanto entra numa prestação seguinte); a elegibilidade mostra esse valor. Avisa quem confere: a agência, quando é ela a pagar
  (`/agency/payments/pay/{campaignId}`), ou o Financeiro da Via Media (`/admin/payments/pay/{campaignId}`).
- IBAN: usa o IBAN validado da conta (`POST /api/v1/organizations/current/iban-requests`, T-01.05). Problemas de
  pagamento: `POST /api/v1/payment-issues` (T-01.03).

Collection: `Docs/postman/via-media-pagamentos-a-receber-participantes.postman_collection.json`.

### Pagamentos a pagar da agência (T-02.10)

Só `AGENCY_ADMIN`; a agência vem da sessão e o que não é dela responde 404. Migration `V25__agency_payables.sql`
(comprovativo e lembretes na fatura do plano, aviso de atraso no `receivable`).

- **Prestações à Via Media (PA-05, pacote "com pagamentos", `payment_by = VIA_MEDIA`):** quando a campanha está
  `ACTIVE`, `REMOVING` ou `COMPLETED` e já tem carros que contam, nasce um `receivable` `AGENCY_TO_PLATFORM` por
  prestação, nas mesmas datas das prestações dos participantes (`InstallmentScheduleService`, o mesmo calendário da
  T-04.04). Valor = soma do que os participantes recebem nessa prestação, com IVA (frota e independente normal +23%,
  isento sem IVA).
- **Faturas do plano (PA-06):** nas mesmas condições e datas, um `plan_charge` por prestação com o plano congelado na
  campanha (`plan_name`, `plan_fee_per_vehicle`) × carros que contam × meses (1 no plano mensal; os meses da campanha
  no pagamento único). Campanhas sem plano congelado não têm fatura.
- `AgencyPayablesJob` (`via-media.agency-payables.cron`, por omissão 07:00 de Lisboa): gera o que falta (não repete) e
  avisa o administrador da agência 2 dias antes, no dia e em atraso, uma vez cada. Desliga-se com
  `via-media.agency-payables.enabled=false`.
- `POST /api/v1/agency/platform-payments/{id}/mark-paid` com `{ "proofFileId" }`: a prestação fica logo `PAID` com o
  comprovativo; os recibos `VIA_MEDIA` dos participantes dessa prestação ficam `fundsReceived` (prontos a pagar em
  T-08.09), e os que forem pedidos depois já nascem assim. Avisa o Financeiro. Repetir devolve o mesmo.
- `POST /api/v1/agency/plan-charges/{id}/mark-paid` com `{ "proofFileId" }`: fatura do plano paga. `planCharges` traz
  `overdue` quando passou a data.
- **Pacote "só plataforma" (`payment_by = AGENCY`):** `direct` lista, por campanha, cada titular (frota ou
  independente) com nome, IBAN, carros, valor por prestação sem IVA, IVA, `nextPaymentOn` e o recibo por tratar
  (`request`). Exceção à privacidade decidida a 24/12/2026: só nestas campanhas a agência vê o nome e o IBAN de quem
  recebe, porque é ela que paga; nunca os contactos nem o nome dos motoristas de uma frota (`driverName` vem `null`).
- `GET /api/v1/agency/receipts`: os recibos dessas campanhas, do mais recente para o mais antigo. A agência pode abrir
  os ficheiros (`GET /api/v1/files/{id}`) e o participante abre o comprovativo do pagamento que recebeu
  (`AgencyPaymentFileAccess`). Os recibos em ZIP por campanha já existem em
  `GET /api/v1/campaigns/{id}/receipts/archive` (T-02.03).
- `POST /api/v1/agency/payments/{id}/decision` com `{ "decision": "OK" | "PAY" | "REJECT", "note", "proofFileId" }`:
  `OK` confere o valor e passa a `APPROVED`; `PAY` aceita, se faltar, e passa a `PAID` (comprovativo opcional);
  `REJECT` (motivo obrigatório: 422 com `fields.note`) volta a `AWAITING_INVOICE` e o participante reenvia no mesmo
  pedido. O participante é avisado em cada passo. Repetir a mesma decisão não muda nada.
- `POST /api/v1/agency/payments/batch-paid` com `{ "ids": [...], "proofFileId" }`: recibos `APPROVED` e prestações à
  Via Media de uma vez; comprovativo obrigatório se houver prestações à Via Media (422 com `fields.proofFileId`).
  Devolve `{ "count" }`.
- `GET /api/v1/agency/payment-file?ids=a,b`: SEPA XML `pain.001.001.03` (uma transferência por recibo `APPROVED`, a
  partir do IBAN da agência). Só com a função `BATCH_PAYMENTS` no plano (422 sem ela) e com o IBAN da agência. Gerar
  o ficheiro já conta como pago (`payment_batch` `PAID`). Pedir de novo exatamente os recibos do lote devolve o mesmo
  ficheiro; só parte deles (ou misturados com outros) dá 422 «… já está paga.», para o banco não pagar duas vezes.
- Repetir um pedido de dinheiro não duplica nada: cada operação vê o estado atual (já pago devolve o mesmo).

Collection: `Docs/postman/via-media-pagamentos-a-pagar-agencia.postman_collection.json` (dados:
`Docs/postman/pagamentos-a-pagar-agencia-dev.sql`).

### Limpeza RGPD (PA-12)

`DataRetentionJob` corre todos os dias às 03:30 (hora de Lisboa) e apaga, em lotes:

- os pontos de GPS 90 dias após o fim da campanha (os km por dia e por concelho ficam);
- as fotos da instalação e da remoção 1 ano após o fim da campanha (as de danos registados e as de pagamento ficam);
- o Cartão de Cidadão e o documento do gerente 1 ano após o encerramento da conta (nas contas ativas ficam).

Com as fotos e os documentos, apaga também os ficheiros no armazenamento. O certificado de matrícula, a certidão
permanente e os dados fiscais ficam sempre. Os prazos e a hora estão em `via-media.retention`. Para desligar a limpeza,
use `RETENTION_ENABLED=false` (nos testes já está desligada).

### Listas de referência (distritos, concelhos e indicativos)

Públicas e sem token, porque o cadastro também as usa. O browser guarda-as em cache durante um dia
(`Cache-Control: max-age=86400`):

- `GET /api/v1/locations`: os 20 distritos e regiões autónomas, cada um com os seus concelhos (308 no total), na
  ordem das listas: `[{ "district": "Aveiro", "municipalities": ["Águeda", ...] }, ...]`.
- `GET /api/v1/phone-codes`: os indicativos de telefone, com Portugal primeiro:
  `[{ "dialCode": "351", "isoCode": "PT", "country": "Portugal" }, ...]`.

Os dados estão nas tabelas `district`, `municipality` e `phone_country_code` (migração `V18`) e são só de
leitura: para mudar a lista, faz-se uma nova migração. Os campos de distrito e concelho das contas, dos veículos
e das campanhas ainda guardam o texto, sem conferir com estas tabelas.

### Ficheiros na nuvem

Todo o ficheiro enviado (logótipos, documentos, comprovativos, fotografias, XML SEPA) é gravado no
Cloudflare R2 ou no Google Cloud Storage e registado em `stored_file`. As entidades guardam um
`FileReference`: duas colunas, `<nome>_file_id` (chave estrangeira para `stored_file`) e `<nome>_url`
(link HTTPS do objeto). A base de dados garante que as duas existem sempre juntas.

**Envio (RNF-08).** Duas chamadas, e o ficheiro nunca passa pela API:

1. `POST /api/v1/files/uploads` com o nome, o tipo e o tamanho. A API confere o formato (PDF, JPG, PNG ou
   HEIC) e o limite (20 MB), regista o ficheiro em `stored_file` como `PENDING` e devolve o `fileId` e um
   link `PUT` assinado, válido 10 minutos, com os cabeçalhos a enviar. O envio vai **sempre para o bucket
   privado**: nada fica público antes de a API validar o conteúdo.
2. O browser ou a app envia o ficheiro diretamente para o R2 com esse link.

Cada pessoa pode ter no máximo 20 envios por concluir nas últimas 24 horas (`maximum-pending-uploads` e
`pending-upload-window`); acima disso, o pedido do link responde `422`.

Depois, a tela envia o `fileId` no seu próprio pedido (documento, IBAN, foto). Na primeira utilização a API
confirma o ficheiro (`FileConfirmationService.ready`): o objeto tem de estar no R2, o conteúdo tem de ser do
formato declarado e o tamanho até 20 MB; calcula o SHA-256 e passa-o a `READY`. O conteúdo é lido em stream:
só os primeiros bytes ficam em memória. Se ainda não foi enviado, responde `409`; se for inválido, apaga o
objeto e o registo e responde `422`. Um ficheiro `PENDING` nunca é usado, e por isso o `GET /api/v1/files/{id}`
devolve sempre `READY` (ou o erro). O `ready` lê e pode apagar objetos no R2, por isso **tem de ser chamado fora
de uma transação**: as telas confirmam o ficheiro antes de abrirem a transação que grava, e o serviço recusa
com `IllegalStateException` se for chamado dentro de uma. Os pendentes esquecidos (o cliente pediu o link e não enviou) saem com
`StoredFileRepository.findPendingCreatedBefore`, que a limpeza agendada (RNF-10) vai usar.

Para ler um ficheiro privado, `GET /api/v1/files/{id}/download-url` devolve um link assinado de 5 minutos.
Vários ficheiros vêm num ZIP com `GET /api/v1/files/archive?ids=...&name=...` (até 100). O ZIP é enviado em
streaming, já com a resposta `200`: se o R2 falhar a meio, o cliente recebe um ZIP incompleto (os ficheiros são
todos confirmados antes de começar, por isso só uma falha do R2 o parte). Cada
ficheiro é lido por quem o enviou, pela equipa da Via Media e por quem um módulo o partilha (`SharedFileAccess`:
os anexos dos problemas com pagamentos são lidos pelas duas partes); as telas com regras próprias
verificam o próprio acesso. As fotos para a marca são cópias sem metadados (`ImageSanitizationService`: só
JPG e PNG, até 40 megapíxeis, por isso as fotos da instalação são enviadas em JPG). No front, o envio é `uploadFile`
(`shared/api/files.ts`), usado pelo `FileField`.

**Configurar o R2.** Sem endpoint, credenciais e bucket privado, a API arranca na mesma, mas os envios
devolvem `503 storage_unavailable`.

1. No Cloudflare, em R2, crie o bucket de desenvolvimento (ex.: `via-media-dev`) e, em *Manage API tokens*,
   um token com *Object Read & Write* só para esse bucket.
2. Ponha o endpoint (`https://<account-id>.r2.cloudflarestorage.com`), as chaves e o bucket em
   `via-media.storage` no `application-dev.yml` (IntelliJ) ou em `STORAGE_*` no `.env` (Docker). Nunca no Git.
3. Em *Settings > CORS policy* do bucket, deixe o front-end enviar e ler:

```json
[
  {
    "AllowedOrigins": ["http://localhost:5173"],
    "AllowedMethods": ["PUT", "GET"],
    "AllowedHeaders": ["content-type", "content-length"],
    "MaxAgeSeconds": 3600
  }
]
```

Em produção, troque a origem pelo domínio do site. O bucket público (`STORAGE_PUBLIC_BUCKET` e
`STORAGE_PUBLIC_BASE_URL`) é opcional e só serve para imagens públicas, como logótipos. Ninguém envia
diretamente para ele: quando houver a tela da marca própria, a API publica uma cópia sem metadados de uma
imagem já confirmada.

### Auditoria automática

Todas as tabelas têm gatilhos que gravam em `audit_change_log` cada `INSERT`, `UPDATE`, `DELETE` e
`TRUNCATE`: tabela, id do registo, dados antes e depois (em `UPDATE` só as colunas que mudaram), quem
agiu, o pedido HTTP, o utilizador da base de dados e a transação. Funciona também para SQL nativo e para
alterações feitas fora da aplicação.

- **Quem agiu:** no início de cada transação, o `AuditingTransactionManager` passa à base de dados o
  utilizador autenticado (`app.actor_id`, `app.actor_name`) e o id do pedido (`app.request_id`, vindo do
  cabeçalho `X-Request-Id` ou gerado pelo `RequestCorrelationFilter`). São variáveis locais à transação,
  seguras com o pool de ligações.
- **Tabelas novas:** o callback `afterMigrate__attach_change_audit.sql` liga a auditoria a qualquer tabela
  criada em migrações futuras, sem passos manuais.
- **Imutável:** a base de dados recusa alterar, apagar ou limpar `audit_change_log`. Na aplicação, a
  entidade `ChangeLogEntry` é só de leitura.
- **Volume:** `gps_point` e `vehicle_position` também são auditadas, o que duplica as escritas dessas
  tabelas. Para as excluir, basta acrescentá-las à lista de exclusões de `audit_attach_change_triggers()`.

### Enums

Todos os enums implementam `DomainEnum` (rótulo e descrição em português; o nome da constante é o código
gravado). Os estados com ciclo de vida implementam `LifecycleEnum`, que declara as transições permitidas:
as entidades mudam de estado só com `status.transitionTo(destino)`, que recusa mudanças inválidas. As
regras de negócio de cada valor vivem no próprio enum (por exemplo `UserStatus.isSignInAllowed()`,
`CampaignVehicleStatus.isSlotHolding()`, `UberCategory.getCampaignCategory()`, `ZoneScope.accepts(...)`).

### Regras de modelação

- Chaves UUID v7 geradas pela aplicação; os pontos GPS e a auditoria usam `bigint` sequencial.
- A tabela de pessoas chama-se `user`, palavra reservada no PostgreSQL: em SQL escreve-se sempre entre
  aspas (`"user"`).
- Enumerações em `varchar` com `CHECK`; dinheiro em `numeric`; datas e horas em `timestamptz` (UTC).
- Sem setters: o estado muda por métodos de domínio que validam as transições (`approve`, `publish`,
  `markPaid`...); os value objects validam-se no construtor.
- Tabelas, colunas e índices declarados explicitamente nas entidades com os mesmos nomes das migrações.
  O esquema real é sempre o das migrações Flyway: os predicados de índices parciais (`WHERE ...`), as
  expressões (`lower(email)`) e a restrição de exclusão da dupla reserva só existem em SQL.
- `@PrePersist`/`@PreUpdate` preenchem `created_at`/`updated_at` e verificam invariantes das entidades.
- Bloqueio otimista (`version`) em tudo o que se altera; o que é só de inserção é `@Immutable`.

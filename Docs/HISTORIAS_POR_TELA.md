# Via Media — Histórias de Usuário por Tela

> As mesmas regras de negócio de [`HISTORIAS_DE_USUARIO.md`](HISTORIAS_DE_USUARIO.md), reorganizadas **por tela**.
>
> - **Cada história é uma tela completa.** Quem a pega faz **o front-end e o back-end** dessa tela (API, regras,
>   banco, testes) e entrega a tela a funcionar de ponta a ponta, sem mocks.
> - **Requisitos não funcionais (RNF)** são as configurações e peças de base do projeto. São feitos à parte,
>   antes das telas que dependem deles.
> - **Processos automáticos (PA)** são tarefas do sistema sem tela (datas, avisos, cálculos). Cada um é feito
>   junto da tela indicada.
> - O detalhe completo de cada regra continua na história de origem (`US-xx.xx`), citada em cada tela.

---

## Como ler cada tela

| Campo | Significado |
|---|---|
| **ID** | `T-AA.NN`: `AA` é a área, `NN` a tela |
| **Quem usa** | Papéis com acesso (ver [Atores](HISTORIAS_DE_USUARIO.md#atores)) |
| **Rota / canal** | Endereço da tela (baseado no protótipo) e se é Web, App ou ambos |
| **Prioridade** | **P1** = sem ela o fluxo principal não funciona · **P2** = fluxo principal completo · **P3** = complemento |
| **Back-end** | ✅ API já existe (só falta a tela) · 🟡 parte feita (modelo de dados ou regra no banco) · ⬜ por fazer |
| **Depende de** | Telas, RNF ou PA que precisam estar prontos antes |
| **Origem** | Histórias de `HISTORIAS_DE_USUARIO.md` que esta tela cumpre |
| **❓** | Depende de uma pergunta ao dono; o **padrão** é o que se faz se não houver resposta |

### Áreas

| Área | Tema | Canal |
|---|---|---|
| **T-00** | Acesso público e cadastro | Web e app |
| **T-01** | Comum a todos os usuários com login | Web e app |
| **T-02** | Agência | Web |
| **T-03** | Marca (anunciante) | Web |
| **T-04** | Participante: frota e motorista independente | Web (frota) e app (independente) |
| **T-05** | Frota (só gestor) | Web |
| **T-06** | Motorista (app) | App |
| **T-07** | Instalador (app) | App |
| **T-08** | Backoffice Via Media | Web |

---

## Definição de pronto (vale para todas as telas)

Uma tela só está pronta quando cumpre **tudo**:

1. **Front-end**
   - Liga na **API real**, sem mocks.
   - Tem os estados de **carregando**, **vazio** e **erro**.
   - Validação dos campos com as mesmas regras da API.
   - Funciona em telemóvel e em computador.
2. **Back-end**
   - Endpoints criados segundo as [normas](NORMAS_DE_DESENVOLVIMENTO.md).
   - Regras de negócio e permissões por papel e por conta: ninguém vê dados de outra conta.
   - Migrations Flyway e testes (serviço e controller).
3. **Regras transversais**
   - Mensagens em português de Portugal.
   - Erros com código estável.
   - Auditoria automática.
   - `Idempotency-Key` nas operações de dinheiro e de reserva.
   - Transições de estado válidas.
   - Privacidade entre partes (ver [Regras transversais](HISTORIAS_DE_USUARIO.md#regras-transversais-valem-para-todas-as-histórias)).
4. **Plano da agência:** se a tela, ou parte dela, depende de uma função do plano, o bloqueio aparece como em **T-02.11**.
5. **Notificações:** os avisos que a tela dispara estão ligados (RNF-09).
6. **Entrega**
   - Critérios de aceitação verificados.
   - PR aberto conforme [`MODELO_PULL_REQUEST.md`](MODELO_PULL_REQUEST.md).
   - Cartão do Trello atualizado.

---

## Ordem sugerida de desenvolvimento

| Onda | Objetivo | Itens |
|---|---|---|
| **0** | Base do projeto | RNF-01 a RNF-12 (os já feitos só se conferem) |
| **1** | Entrar, cadastrar e validar contas | T-00.01 a T-00.05, T-01.01, T-01.02, T-01.05, T-08.02, T-08.03, T-08.05 |
| **2** | Carros e motoristas | T-05.02, T-05.03, T-06.03, T-08.06 |
| **3** | Agência prepara campanhas | T-02.05, T-02.06, T-02.12, T-08.11, T-02.02, T-02.01 |
| **4** | Participação | T-04.01, T-04.02, T-04.03 + PA-02, PA-03 |
| **5** | Instalação e execução | T-07.01, T-07.02, T-06.01, T-06.02, T-02.03 + PA-01, PA-04 |
| **6** | Dinheiro | T-04.04, T-02.10, T-08.08, T-08.09 + PA-05, PA-06 |
| **7** | Marca, relatórios, painéis e complementos (P2/P3) | Restantes |

> Com o prazo apertado, faça **todas as P1** antes das P2 e deixe as P3 para o fim.

---

# Requisitos não funcionais (configuração do projeto)

Feitos **à parte e antes** das telas. Não são telas; são a base que todas usam.

### RNF-01 · Projeto front-end (indexável pelo Google)
- **Objetivo:** as páginas públicas têm de ser **indexadas pelo Google** e mostrar **pré-visualização** quando
  o link é partilhado no WhatsApp, LinkedIn ou Facebook. Numa SPA React comum, o HTML que chega ao robô vem
  vazio e o conteúdo só aparece depois de o JavaScript correr:
  - o Google indexa mais devagar e com menos fiabilidade;
  - os outros motores e as redes sociais não leem o conteúdo nem as meta tags.
- **Solução:** React com **React Router 8 em modo framework** (Vite 8, React 19).
  - As **páginas públicas** são **pré-renderizadas em HTML no build** (SSG) e chegam ao robô já com o texto e as
    meta tags.
  - As **áreas com login** continuam SPA. Não precisam de SEO e o Capacitor (app) continua a funcionar, porque o
    resultado do build é estático.
  - A stack do protótipo (`via-media-prototipo`) é mantida: React Query, React Hook Form + Zod, Zustand,
    MapLibre, Capacitor. As rotas do React Router v6 migram com pouca alteração.
  - Alternativa equivalente, se a equipa preferir: Next.js para o site público e uma SPA Vite para o app.
    São dois projetos.
- **Requisitos de SEO (páginas públicas)**
  - HTML completo na resposta do servidor, sem depender de JavaScript para mostrar o conteúdo.
  - **Meta tags por página** (export `meta` de cada rota):
    - `title` e `description` únicos;
    - `canonical`;
    - `robots`;
    - Open Graph (`og:title`, `og:description`, `og:image`, `og:url`, `og:type`, `og:locale=pt_PT`);
    - Twitter Card.
  - `<html lang="pt-PT">`, um `h1` por página e títulos em hierarquia.
  - **URLs limpas e em português** (`/para-agencias`, `/para-frotas`, `/para-motoristas`, `/planos`), com
    redirecionamento 301 das antigas.
  - **`sitemap.xml`** gerado no build com todas as páginas públicas e **`robots.txt`**.
  - **Dados estruturados** JSON-LD: `Organization`, `WebSite` e, nas páginas que tiverem, `FAQPage`.
  - Imagens com `alt`, dimensões definidas, formato WebP/AVIF e carregamento preguiçoso abaixo da dobra.
  - Página 404 real, com código HTTP 404.
  - **Desempenho:** Core Web Vitals no verde (LCP < 2,5 s, CLS < 0,1, INP < 200 ms). Lighthouse SEO ≥ 95 e
    Performance ≥ 90 em telemóvel.
- **Áreas privadas** (`/agency`, `/brand`, `/fleet`, `/driver`, `/installer`, `/admin`, `/perfil`, convites e
  ativação):
  - **não indexar**: `noindex, nofollow` e fora do sitemap;
  - bloqueadas no `robots.txt`.
- **Base do projeto**
  - Lint, formatação e estrutura de pastas por área (`public`, `agency`, `brand`, `fleet`, `driver`,
    `installer`, `admin`, `common`).
  - Variáveis de ambiente por ambiente.
  - Remover o MSW (mocks) à medida que cada tela liga à API.
- **Pronto quando**
  - `npm run dev` e `npm run build` funcionam.
  - "Ver código-fonte" de uma página pública mostra o texto e as meta tags, sem JavaScript.
  - O `sitemap.xml` e o `robots.txt` são gerados.
  - O Lighthouse cumpre as metas.
  - O link partilhado no WhatsApp mostra a pré-visualização.
  - O build do Capacitor continua a funcionar.
  - As normas de front estão escritas (acrescentar uma secção às normas).
- **Depois de publicar:** registar o domínio no **Google Search Console** e enviar o sitemap.
- **Estado:** ✅ feito no projeto `via-media-web` (07/12/2026): build com a página inicial pré-renderizada, sitemap, robots, 404 real e Lighthouse em telemóvel com SEO 100, Performance 100 e Acessibilidade 100. Pendente: definir o domínio definitivo (`VITE_SITE_URL`) e registar no Google Search Console.

### RNF-02 · Ambiente local
- **O quê:** `docker compose` com PostgreSQL, Keycloak e Mailpit (e-mails de teste); `.env.example`; README
  de arranque.
- **Pronto quando:** qualquer pessoa sobe o ambiente e a API com um comando.
- **Estado:** ✅ feito (07/12/2026). `docker compose --profile app up -d --build` sobe base, Keycloak, Mailpit,
  API e front-end (`via-media-web`, em http://localhost:5173). README de arranque nos dois projetos.

### RNF-03 · Autenticação e sessão (Keycloak + front)
- **O quê:**
  - Realm e clientes (web e app) no Keycloak.
  - Login OIDC com PKCE no front, renovação automática do token e logout.
  - Guarda de rotas por papel e redirecionamento de cada papel para a sua área.
  - Tratamento dos erros `401 invalid_token`, `account_not_provisioned`, `account_suspended`,
    `403 mfa_required`, `account_blocked`.
  - Política de senha.
  - Sessão de 30 min sem uso ou 10 h no total.
  - Segundo fator obrigatório para a equipa Via Media.
  - Tema do Keycloak com a marca Via Media e em PT-PT.
- **Origem:** US-01.01, US-01.02, US-01.03, US-01.07
- **Estado:** ✅ feito (07/12/2026). Login OIDC com PKCE no front (tokens só em memória, renovação
  automática, logout no Keycloak), guarda por papel, tratamento dos erros de sessão, cliente `via-media-app`
  e tema `via-media` em PT-PT.

### RNF-04 · Cliente HTTP e contrato de erros
- **O quê:**
  - Cliente único da API com token, `Idempotency-Key` automático nas operações marcadas e paginação padrão.
  - Mapa de códigos de erro → mensagens PT-PT.
  - Erros de campo (`400`) mostrados junto do campo.
  - Documentação OpenAPI (springdoc) publicada.
- **Estado:** ✅ feito (08/12/2026). Cliente único com token, `Idempotency-Key` automático (`idempotent: true`) e
  paginação padrão (`api.page`); mapa de códigos → mensagens PT-PT (`shared/api/errors.ts`); erros de campo em
  `fields`, mostrados junto do campo; todos os erros da API com `code`; OpenAPI com login e erros documentados.

### RNF-05 · Layout base e componentes
- **O quê:**
  - Estrutura de cada área: menu lateral na web, barra inferior no app e menu filtrado por papel e por
    funções do plano.
  - Componentes: tabela com filtros e paginação, formulário, envio de ficheiros, pré-visualização de
    PDF e imagem, mensagens, confirmação, estados vazios e o seletor de distrito e concelho.
  - Formatos: euro, datas, fuso `Europe/Lisbon` na tela e UTC no banco.
  - Validadores partilhados: NIF com dígito de controlo, IBAN, matrícula `XX-XX-XX`, código postal
    `0000-000`, telefone.
- **Estado:** ✅ feito (08/12/2026). O protótipo já tinha a maioria; acrescentados a paginação das tabelas
  (`Pagination`), a janela de confirmação (`confirmAction`, no lugar do `confirm()` do browser), o seletor
  partilhado de distrito e concelho (`DistrictMunicipalityFields`) e o menu da agência filtrado pelas funções do
  plano. Lista dos componentes em `via-media-web/Docs/PADRAO_DE_PAGINAS.md` (secção 5.1).

### RNF-06 · App móvel (Capacitor)
- **O quê:**
  - Build Android e iOS e permissões de câmara, localização (também em segundo plano) e notificações.
  - Armazenamento local para envios sem internet.
  - Publicação nas lojas ou distribuição interna para o piloto.
- **Estado:** 🟡 configuração Capacitor no protótipo

### RNF-07 · Câmara com prova de captura
- **O quê:** componente do app + endpoints que todas as telas com foto usam:
  - O app pede ao servidor um **código de uso único** de validade curta.
  - Tira a foto **só pela câmara**, nunca da galeria.
  - Envia hash, hora, GPS e assinatura do aparelho.
  - O servidor **marca para revisão** quando:
    - a hora da foto difere mais de 10 min da hora do servidor;
    - a foto não tem GPS, ou foi tirada a mais de 3 km do local esperado;
    - a localização é simulada.
  - Sem internet, a foto fica guardada e é enviada depois.
- **Usado por:** T-07.02, T-07.03, T-04.03, T-04.04
- **Origem:** US-10.02
- **Estado:** 🟡 modelo da prova de captura no banco

### RNF-08 · Armazenamento de ficheiros
- **O quê:**
  - Armazenamento na nuvem compatível com S3 e envio direto do app ou browser com URL assinada.
  - Formatos PDF, JPG, PNG, HEIC e limite de tamanho.
  - Cópias de fotos **sem metadados pessoais** para a marca.
  - Download de vários ficheiros em ZIP.
- **Origem:** US-05.01, US-13.03, US-14.02
- **Estado:** ✅ feito (08/12/2026). Cloudflare R2 (S3) com link assinado de envio e de leitura, PDF, JPG, PNG e
  HEIC até 20 MB, cópia de fotos sem metadados (JPG e PNG) e ZIP de vários ficheiros. Envio em duas chamadas:
  o pedido do link já regista o ficheiro como pendente; a API confirma o conteúdo (formato real e SHA-256) na
  primeira utilização. O envio é sempre privado (o bucket público só recebe cópias publicadas pela API) e cada
  pessoa tem até 20 envios por concluir em 24 h. Falta na RNF-10: a limpeza agendada dos pendentes esquecidos. No front, `uploadFile` e o `FileField` no modo http; cada tela liga o `id` do ficheiro quando for
  ligada à API.

### RNF-09 · Envio de notificações (e-mail, push e app)
- **O quê:**
  - Serviço único que grava a notificação (para a central, T-01.02) e envia por e-mail (SMTP, modelos PT-PT)
    e push (FCM/APNs).
  - As telas e os processos chamam este serviço; a lista de gatilhos está em PA-07.
- **Origem:** US-19.01, US-19.02
- **Estado:** 🟡 o ponto de disparo existe (`NotificationService.notify`): grava na central (T-01.02), respeita as
  preferências e põe na fila (`notification_delivery`) a entrega push quando a pessoa tem um dispositivo. Faltam o
  registo dos dispositivos, o envio real (FCM/APNs e e-mail SMTP) e os gatilhos de PA-07.

### RNF-10 · Tarefas agendadas
- **O quê:** agendador que sobrevive a reinícios e **não corre em duplicado** (lock no banco). É a base de
  todos os PA.
- **Origem:** US-07.07
- **Estado:** ⬜

### RNF-11 · Segurança, auditoria e privacidade
- **O quê:**
  - Auditoria automática de criação, alteração e remoção (✅ feito).
  - CORS, cabeçalhos de segurança e limite de pedidos.
  - Regra de privacidade entre partes aplicada no back-end, nunca só escondida na tela:
    - a agência nunca vê o nome nem o contacto do motorista;
    - a marca não vê frotas, motoristas nem valores dos participantes.
  - Controlo por funções do plano no back-end.
- **Estado:** 🟡 auditoria e segurança da API feitas

### RNF-12 · Ambientes, CI/CD e operação
- **O quê:**
  - Pipeline com build e testes em cada PR.
  - Ambientes de testes e produção, deploy na VPS, HTTPS e backups diários do banco.
  - Logs e health check (Actuator).
  - Dados de exemplo (seed) para o ambiente de testes.
- **Estado:** ⬜

---

# Processos automáticos (sem tela)

Cada processo é feito **junto da tela indicada**, pela mesma pessoa.

| ID | Processo | Fazer junto de | Origem |
|---|---|---|---|
| **PA-01** | **Ciclo de vida da campanha**: `OPEN ⇄ FILLED` → `INSTALLING` (dia da instalação) → `ACTIVE` (baixa do último carro) → `REMOVING` (dia seguinte ao fim) → `COMPLETED` | T-02.03 | US-07.07, US-12.01 |
| **PA-02** | **Divulgação** ao publicar: avisar contas elegíveis (conta aprovada, carro `ACTIVE`, categoria, zona, público, sem campanha sobreposta), ordenadas pela reputação | T-02.02 | US-07.04 |
| **PA-03** | **Confirmações e fecho**: 72 h pedido de confirmação; 48 h sem resposta → `RELEASED` e "Vaga aberta"; 24 h fecha inscrições, `FINAL_CONFIRMED`, lembrete, lista do instalador, aviso à agência se faltarem carros | T-04.03 | US-09.01, US-09.02, US-09.03 |
| **PA-04** | **Localização**: receber pontos em lote, recusar pontos inválidos (>200 km/h, precisão >100 m, simulada, fora de ordem), km por dia/matrícula/concelho, última posição; aviso após 24 h sem pontos | T-06.02 | US-11.02, US-11.03 |
| **PA-05** | **Prestações**: gerar as prestações de cada participante (única ou mensal, IVA conforme o regime) e as prestações da agência à Via Media; avisos 48 h antes e no dia; fim do prazo de reclamação → `COMPLETED` e pagamento final | T-04.04 | US-15.01, US-16.02, US-12.03 |
| **PA-06** | **Cobrança do plano**: a partir da campanha `ACTIVE`, nas datas das prestações, preço congelado × carros ativos | T-08.08 | US-16.03 |
| **PA-07** | **Gatilhos de notificação**: tabela completa em US-19.02 (inclui avisos à marca, US-13.04) | Cada tela que dispara o aviso | US-19.02, US-13.04 |
| **PA-08** | **Pagamento marca → agência em atraso**: `OVERDUE` no dia seguinte; avisos 3 dias antes e no dia | T-02.09 | US-16.01 |
| **PA-09** | **Reputação** de 0 a 100: começa em 50; +1 por campanha concluída sem reclamação; −10 por no-show; −5 por desistência antes da instalação; −15 por desistência durante a campanha | T-08.12 | US-21.04 |
| **PA-10** | **Verificação antifraude de documentos** (serviço externo; sem contrato, tudo vai para revisão manual) | T-08.05 | US-05.02 |
| **PA-11** | **Lembrete da lista de modelos**: avisar a Administração 30 dias após a última atualização | T-08.06 | US-04.05 |
| **PA-12** | **Limpeza de dados (RGPD)**: pontos de GPS 90 dias após o fim da campanha (os km agregados ficam); fotos da instalação e da remoção 1 ano após o fim da campanha; Cartão de Cidadão e documento do gerente 1 ano após o **encerramento da conta** (nas contas ativas ficam); certificado de matrícula, certidão permanente e dados fiscais ficam sempre (10 anos) | T-01.01 | US-22.04 |

---

# T-00 · Acesso público e cadastro

### T-00.01 · Login e páginas do Keycloak
> **Como** qualquer usuário, **quero** entrar, recuperar a senha, ativar a conta e configurar o segundo fator
> **para** aceder à minha área com segurança.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Todos | `/entrar` + páginas do Keycloak · Web e app | P1 | ✅ | RNF-03 |

**Origem:** US-01.01, US-01.02, US-01.03 (configuração do autenticador no login)

**O que a tela faz**
- Botão "Entrar" que leva ao login do Keycloak (com o tema Via Media) e volta para a área do papel.
- Páginas do Keycloak traduzidas e com a marca:
  - login;
  - esqueci a senha;
  - nova senha;
  - definir a senha na ativação;
  - configurar o autenticador (QR code);
  - código de 6 dígitos.
- Mensagens de bloqueio por tentativas (espera de 1 a 15 min).

**Critérios de aceitação**
1. Dado um usuário ativo, quando entra, então chega à área do seu papel (agência, marca, frota, motorista,
   instalador ou backoffice).
2. Dado 5 senhas erradas, então vê a mensagem de espera.
3. Dado "esqueci a senha" com um e-mail não registado, então vê a mesma mensagem de sucesso que com um e-mail
   registado.
4. Dado um membro da equipa Via Media sem segundo fator, então o Keycloak obriga a configurá-lo.

---

### T-00.02 · Cadastro de empresa
> **Como** agência, marca direta ou frota, **quero** criar a minha conta sozinha **para** começar a usar a
> plataforma.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Público | `/cadastro` · Web | P1 | ✅ | RNF-03, RNF-05, RNF-09 |

**Origem:** US-02.01, US-22.01 (aceite dos termos), E17 (escolha do plano)

**Campos**
- Tipo: agência, marca com contrato direto ou frota.
- Nome e NIF da empresa, com dígito de controlo e único na plataforma.
- E-mail, único na plataforma.
- Morada, código postal, distrito e concelho.
- Responsável: nome, e-mail e telefone.
- Agência e marca direta escolhem o **plano** (os planos ativos e as funções de cada um).
- Aceite dos **termos de uso e da política de privacidade**, com versão, data e hora.

**Back-end**
- Cria a organização em `PENDING` e o primeiro usuário (administrador) no Keycloak.
- Envia o e-mail de ativação: confirmar o e-mail e definir a senha.
- Avisa a Operações Via Media de que há uma conta nova.
- Uma conta `PENDING` completa dados e envia documentos, mas não publica campanhas nem reserva vagas.

**Critérios de aceitação**
1. Dado um NIF inválido ou já registado, então o cadastro é recusado com a mensagem no campo.
2. Dado um cadastro válido, então a conta fica `PENDING`, o responsável recebe o e-mail de ativação e a conta
   aparece em T-08.02.
3. Sem aceitar os termos, o cadastro não avança.

- **Estado:** ✅ back-end feito (08/12/2026). `GET /plans`, `POST /signup` e `POST /signup/track` públicos;
  conta `PENDING`, responsável no Keycloak sem senha (e-mail de ativação), aceite dos termos com versão, data e
  hora (`terms_acceptance`) e `OrganizationSignedUpEvent` pronto para o aviso à Operações quando a RNF-09 existir.
  As rotas públicas têm limite de pedidos por IP e anti-bot (Turnstile, desligado até haver chave).
  O IBAN sai do cadastro (envia-se depois, com os documentos). Falta: o front passar a este contrato
  (sem senha, com distrito, concelho e aceite dos termos) e o bloqueio de campanhas e reservas para contas
  `PENDING`, quando esses endpoints existirem.

---

### T-00.03 · Cadastro de motorista independente
> **Como** motorista dono do próprio carro, **quero** registar-me no app **para** receber campanhas.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Público | `/cadastro` (tipo independente) · App | P1 | ✅ | T-00.02, RNF-08 |

**Origem:** US-02.02, US-02.06 (primeiro IBAN), US-04.01 (primeiro veículo), US-05.01 (documentos), US-22.01

**Passos da tela**
1. **Dados pessoais**
   - Nome, e-mail e telefone.
   - NIF de pessoa (começa por 1, 2 ou 3).
   - Regime de IVA: isento ou normal.
2. **IBAN** com comprovativo bancário.
3. **Primeiro veículo:** os mesmos campos de T-05.02.
4. **Documentos**
   - Cartão de Cidadão (frente e verso).
   - Certificado de matrícula (frente e verso).
5. **Aceite dos termos.**

**Back-end:** cria a organização `INDEPENDENT` em `PENDING`, com o próprio motorista. O IBAN e o veículo
ficam também pendentes de validação.

**Critérios de aceitação**
1. Dado o cadastro concluído, então a conta, o IBAN e o veículo ficam pendentes de validação.
2. Dado um NIF de empresa, então é recusado.

**✅ Respondido (10/12/2026):** o sistema não distingue carros TVDE de carros particulares: qualquer carro serve.

**Estado do back-end:** feito. `POST /api/v1/signup/independent` (sem senha e sem ficheiros); depois de entrar, o
comprovativo do IBAN (`POST /api/v1/organizations/current/iban-proof`) e os documentos (`POST /api/v1/documents`).
Marcas e modelos em `GET /api/v1/vehicle-catalog` (cópia da lista da Uber); fora da lista, o pedido de inclusão
(`/api/v1/vehicle-requests`) é decidido pela Via Media em `/api/v1/admin/vehicle-requests`.

---

### T-00.04 · Registo por link de convite
> **Como** pessoa convidada (motorista de uma frota, pessoa de uma empresa ou conta criada pela Via Media),
> **quero** abrir o link e completar o registo **para** entrar já ligado à empresa certa.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Convidados | `/convite/:token`, `/ativar/:token` · Web e app | P1 | ✅ | T-00.01 |

**Origem:** US-03.02 (lado do motorista), US-02.03 (lado de quem ativa), US-02.04 (lado do convidado)

**O que a tela faz**
- Valida o link: se existe, se ainda não expirou (padrão: 7 dias) e se ainda tem usos disponíveis.
- Mostra para que empresa é o convite e pede os dados que faltam.
- **Motorista de frota com carro próprio:** pede também o IBAN e o comprovativo. Quem valida é a frota.
- No fim, leva à definição da senha no Keycloak.

**Critérios de aceitação**
1. Dado um link válido, quando o motorista se regista, então entra como `FLEET_DRIVER` ligado à frota.
2. Dado um link expirado ou já usado, então vê o aviso e não consegue registar-se.
3. Dado uma conta criada pela Via Media, quando o responsável ativa, então entra já com a conta `APPROVED`.

**Estado do back-end:** feito (`GET`/`POST /api/v1/invitations/{token}` e `/api/v1/account-invites/{token}`). Sem
senha na API: o Keycloak envia o e-mail para a definir. O comprovativo do IBAN do motorista com carro próprio
envia-se depois de entrar. Falta: a criação dos convites (T-05.03 e administração) e o front passar a este contrato.

---

### T-00.05 · Estado da conta (pendente, recusada, bloqueada)
> **Como** usuário de uma conta que ainda não está aprovada ou que foi penalizada, **quero** ver
> claramente o estado e o que posso fazer **para** resolver.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Todos | Faixa e página de estado em todas as áreas · Web e app | P1 | ✅ | T-00.01 |

**Origem:** US-01.07, US-02.05 (ver o motivo e corrigir), US-06.01 (marca ainda não validada),
US-21.02 (conta bloqueada só consulta), US-22.01 (aceitar uma nova versão dos termos)

**O que a tela faz**
- **Pendente:** avisa que a conta está em análise e mostra o que falta (documentos, IBAN).
- **Recusada:** mostra o motivo, permite corrigir os dados e reenviar para análise.
- **Bloqueada:** a área fica só de consulta (histórico, pagamentos pendentes) e tem um botão para recorrer
  (T-01.04).
- **Suspensa:** não entra; vê a mensagem com o motivo.
- **Marca ainda não validada:** vê o aviso de validação pendente.
- **Nova versão dos termos:** pede o novo aceite antes de continuar.

**Critérios de aceitação**
1. Dado uma conta suspensa, então recebe `401 account_suspended` e vê a mensagem.
2. Dado uma conta bloqueada, quando tenta alterar algo fora do perfil, então a tela não deixa e a API
   devolve `403 account_blocked`.
3. Dado uma conta recusada, então vê o motivo e consegue reenviar.

**Estado do back-end:** feito.
- `GET /api/v1/me` traz `approval`, `approvalNote` (só na recusada), `statusReason` e `termsAcceptanceRequired`.
- `GET /api/v1/me/account-status` mostra o que falta enviar.
- `POST /api/v1/organizations/current/resubmission` pede nova análise de uma conta recusada.
- `GET /api/v1/me/blocked-account` e `POST /api/v1/me/account-alerts/{id}/seen` servem a página da conta bloqueada.
- `POST /api/v1/me/terms-acceptance` aceita a nova versão dos termos.
- A conta suspensa recebe `401 account_suspended` com o motivo no `detail`.

---

# T-01 · Comum a todos os usuários

### T-01.01 · O meu perfil e segurança
> **Como** usuário, **quero** ver e editar os meus dados e gerir a segurança e a privacidade da conta.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Todos | `/perfil` · Web e app | P1 | ✅ | T-00.01 |

**Origem:** US-01.03, US-01.04, US-01.05, US-01.06, US-19.03, US-22.02, US-22.03 (+ PA-12)

**O que a tela mostra e faz**
- **Dados:** nome, e-mail, telefone, conta e níveis de acesso. O endpoint `GET /api/v1/me` já existe (✅).
- **Editar contacto:**
  - nome com até 150 caracteres;
  - telefone com indicativo e 9 a 12 algarismos;
  - o e-mail muda pelo Keycloak, com confirmação no novo endereço;
  - NIF e IBAN **não** mudam aqui.
- **Segundo fator:** ligar ou desligar com `GET/PUT /api/v1/me/security/mfa` (✅).
  - Desligar exige ter entrado com o código há menos de 5 min.
  - A equipa Via Media não pode desligar.
- **Terminar todas as sessões** com `POST /api/v1/me/security/sessions/revoke` (✅).
- **Preferências de notificação** (P3): só "novas campanhas" e marketing podem ser desligados.
- **Exportar os meus dados** (P3): ficheiro com perfil, veículos, campanhas, pagamentos e consentimentos.
- **Encerrar a conta** (P3):
  - recusado com campanhas em curso ou pagamentos pendentes;
  - os dados pessoais são apagados ou anonimizados;
  - os dados fiscais ficam 10 anos.

**Critérios de aceitação**
1. Dado um telefone inválido, então a gravação é recusada com o erro no campo.
2. Dado um pedido para desligar o segundo fator sem login recente com código, então pede novo login
   (`401 step_up_required`).
3. Dado um membro da equipa Via Media, então a opção de desligar o segundo fator não aparece e a API devolve `422`.
4. Dado campanhas em curso, quando pede o encerramento, então é recusado com o motivo.

**Estado do back-end:** feito.
- `PUT /api/v1/me/contact`: o nome e o telefone.
- O e-mail muda no Keycloak (`kc_action=UPDATE_EMAIL`) e passa para a conta no primeiro pedido com o novo e-mail
  confirmado.
- A equipa da Via Media recebe `422` ao desligar o segundo fator, antes do `401 step_up_required`.
- `GET/PUT /api/v1/me/notification-preferences`.
- `GET /api/v1/me/data-export`.
- `POST /api/v1/me/account-closure`.
- A limpeza RGPD (PA-12) corre todos os dias.

---

### T-01.02 · Central de notificações
> **Como** qualquer usuário, **quero** ver as minhas notificações **para** não perder nada.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Todos | Sino no topo + `/notificacoes` · Web e app | P1 | 🟡 | RNF-09 |

**Origem:** US-19.01

**O que a tela faz**
- Lista as notificações com as não lidas em destaque e um contador no sino.
- Permite marcar uma ou todas como lidas.
- Cada notificação tem um link para o item a que se refere.
- No app, recebe as notificações push.

**Critérios de aceitação**
1. Dado uma notificação nova, então o contador sobe e ela aparece no topo da lista.
2. Quando clico, então fica lida e abre o item.

**Estado do back-end:** feito na API; o push depende da RNF-09.
- `GET /api/v1/notifications?unreadOnly=&page=&size=`: mais recentes primeiro, com `unread` (o contador do sino) e a
  página. Cada notificação: `id`, `at`, `title`, `body`, `link` (sempre um caminho da aplicação) e `read`.
- `POST /api/v1/notifications/{id}/read` e `POST /api/v1/notifications/read-all`: `204`. A de outra pessoa dá `404`.
  Uma conta bloqueada também pode marcar as suas.
- Disparo para os outros módulos: `NotificationService.notify(pessoa, tópico, título, texto, link)`.
- Falta: o registo dos dispositivos e o envio push/e-mail (RNF-09) e o front passar do array para a página com `unread`.

---

### T-01.03 · Problemas com pagamentos (lista e conversa)
> **Como** quem paga ou recebe, **quero** abrir e acompanhar um problema com um pagamento **para**
> resolvê-lo com a outra parte.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Agência, marca, frota, independente, motorista com carro próprio, Via Media | `/<área>/problems`, `/<área>/problems/:kind/:id` · Web e app | P2 | ✅ | T-04.04 |

**Origem:** US-15.07, US-18.02 (reportar um problema com um repasse)

**O que a tela faz**
- **Lista** com filtros: abertos ou resolvidos, e tipo.
- **Abrir problema** com o motivo: não recebi, valor diferente ou outro. Quem paga também pode abrir por
  recibo recusado.
- **Conversa** entre as duas partes: mensagens até 2000 caracteres, com anexos.
- Botão **pedir ajuda à Via Media**: a Via Media entra na conversa e decide.
- Estados: `OPEN` → `ANSWERED` → `ESCALATED` → `RESOLVED`, com nota de resolução.
- Vale para pagamentos ao participante, entre empresas e repasses.

**Critérios de aceitação**
1. Dado um problema aberto, então a outra parte é avisada e consegue responder.
2. Dado o pedido de ajuda, então o problema fica `ESCALATED` e aparece em T-08.12.

**Estado do back-end:** feito na API (sem migration nova: usa `payment_issue` e `payment_issue_message` da V10).
- `GET /api/v1/payment-issues?resolved=&kind=&page=&size=` (página), `GET /api/v1/payment-issues/{kind}/{id}` (com as
  mensagens), `POST /api/v1/payment-issues`, `POST .../{kind}/{id}/messages`, `.../escalate` e `.../resolve`.
- Partes: recibo (`PAYOUT`) = participante ↔ agência ou Via Media; entre empresas (`RECEIVABLE`) = marca → agência ou
  agência → Via Media; repasse (`REPASSE`) = frota (gestor) → motorista. O `{id}` é o id do pagamento.
- Quem recebe abre depois de pago (`NOT_RECEIVED`, `WRONG_AMOUNT`, `OTHER` com descrição); quem paga abre por
  `RECEIPT_REJECTED` num recibo `REJECTED`. Mensagens até 2000 caracteres com `fileId` (RNF-08).
- Critério 1: quem paga recebe a notificação e a sua resposta passa o problema a `ANSWERED`. Critério 2: o pedido de
  ajuda deixa-o `ESCALATED` e visível (e avisado) ao Financeiro e à Administração, que decidem com nota.
- Quem não é parte recebe `404`. Testes em `PaymentIssueTests`.
- Falta: os ecrãs que criam os pagamentos (T-04.04, T-08.08, T-08.09); recusar um recibo em T-08.09 deve abrir o
  problema `RECEIPT_REJECTED` e reenviar/aceitar o recibo a partir da conversa; o front passar do array para a página e
  de `attachmentName` para `fileId`.

---

### T-01.04 · Alertas e recursos
> **Como** pessoa alertada ou bloqueada, **quero** ver o alerta e responder com a minha justificação
> **para** pedir a revisão.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Frota, independente, agência | Faixa de aviso + `/alertas` · Web e app | P2 | 🟡 | T-08.12 |

**Origem:** US-21.01 (lado de quem recebe), US-21.03

**O que a tela faz**
- Mostra o alerta ativo: motivo, mensagem e prazo para corrigir.
- Regista quando a pessoa abriu o alerta, como prova de que o viu.
- **Recorrer:** texto e anexos. A Via Media aceita ou recusa com uma resposta.

**Critérios de aceitação**
1. Dado um alerta, quando a pessoa o abre, então fica registada a data em que o viu.
2. Dado um recurso aceite, então o alerta sai ou a conta é desbloqueada.

**Estado do back-end:** parte feita (lado de quem recebe).
- `GET /api/v1/me/account-alerts` lista os alertas da pessoa; `POST /api/v1/me/account-alerts/{id}/seen` regista
  quando os viu (critério 1).
- `POST /api/v1/me/account-alerts/{id}/appeal` envia o recurso (só texto, 20 a 2000 caracteres; um por alerta em
  vigor). Funciona com a conta bloqueada.
- Falta: os anexos do recurso; a decisão da Via Media e o desbloqueio da conta quando o recurso é aceite (T-08.12;
  no domínio, aceitar já encerra o alerta); avisar a equipa da Via Media de um recurso novo (central de notificações).

---

### T-01.05 · Dados da empresa, documentos e IBAN
> **Como** agência, marca ou frota, **quero** manter os dados da empresa, os documentos e o IBAN **para** ter
> a conta validada e receber na conta certa.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `AGENCY_ADMIN`, `FLEET_MANAGER`, `ADVERTISER_USER` | `/<área>/company` · Web | P1 | ✅ | T-00.02, RNF-08 |

**Origem:** US-05.01 (documentos da empresa), US-02.06 (pedir alteração do IBAN)

**O que a tela faz**
- **Dados da empresa:** os dados do cadastro. Os dados fiscais só mudam com nova validação.
- **Documentos**
  - Certidão permanente e documento do gerente.
  - Estado de cada documento: `UPLOADED`, `VERIFYING`, `APPROVED`, `REJECTED` (mostra o motivo) e `MANUAL_REVIEW`.
  - Reenvio dos documentos recusados.
- **IBAN** (só quem recebe pagamentos)
  - Mostra o IBAN validado atual e o pedido de alteração em curso.
  - O IBAN novo leva o comprovativo bancário e o titular tem de ser a própria empresa.
  - O IBAN novo **só vale depois de validado** (em T-08.02). Até lá, os pagamentos vão para o antigo, ou
    ficam retidos se não houver nenhum.

**Critérios de aceitação**
1. Dado um IBAN com dígito de controlo errado, então é recusado na hora.
2. Dado um IBAN novo pendente e um pagamento a sair, então o pagamento usa o IBAN antigo validado.
3. Dado um documento recusado, então vejo o motivo e consigo reenviar.

**Estado do back-end:** feito (14/12/2026).
- `GET/PUT /api/v1/organizations/current/company`: os dados da empresa (o NIF não muda por aqui), o IBAN validado
  mascarado e o pedido de IBAN mais recente.
- `POST /api/v1/organizations/current/iban-requests`: IBAN novo da frota com o comprovativo; o dígito de controlo errado
  é recusado na hora (`422`), só há um pedido por validar (`409`) e o IBAN da conta só muda quando a Via Media o aprova.
- `POST /api/v1/documents` aceita a certidão permanente e o documento do gerente (verso opcional); `GET /api/v1/documents`
  lista os documentos da conta com o estado e o motivo da recusa. O recusado volta a enviar-se; o que está por validar não.
- As escritas ficam em `/organizations/current`, não em `/me`, para respeitarem a conta bloqueada e o segundo fator.
- Falta: a validação dos documentos e do IBAN pela Via Media (T-05.02 e T-08.02), o aviso às Operações de um IBAN novo
  (RNF-09) e o front passar a este contrato (rotas, `kind` em inglês e envio por `fileId`).

---

### T-01.06 · Pessoas da minha empresa
> **Como** administrador da agência ou gestor da frota, **quero** convidar e gerir as pessoas da minha empresa
> **para** dividir o trabalho.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `AGENCY_ADMIN`, `FLEET_MANAGER` | `/<área>/company` (aba Pessoas) · Web | P2 | ✅ | T-00.04 |

**Origem:** US-02.04

**O que a tela faz**
- **Lista** das pessoas da empresa, com o papel e o estado.
- **Convidar:**
  - a agência convida `AGENCY_ADMIN` ou `AGENCY_USER`;
  - a frota convida outros gestores.
- **Desativar** uma pessoa da empresa.

**Regras**
- Ninguém desativa a si próprio, nem o último administrador.
- O `AGENCY_USER` não mexe em plano, IBAN, pagamentos nem marca branca. Isto é aplicado no back-end.

**Critérios de aceitação**
1. Dado um convite, então a pessoa recebe o link e entra ligada à mesma empresa.
2. Dado o último administrador, quando tentam desativá-lo, então é recusado.

**Estado do back-end:** feito (14/12/2026).
- `GET /api/v1/organizations/current/members`: as pessoas da empresa (`AGENCY_ADMIN` e `AGENCY_USER` na agência,
  `FLEET_MANAGER` na frota) com `roles`, `status` e `lastLoginAt` (vazio enquanto a pessoa convidada não entrou). Os
  motoristas e as contas encerradas não aparecem.
- `POST /api/v1/organizations/current/members` (`{ "name", "email", "role" }`): a agência convida `AGENCY_ADMIN` ou
  `AGENCY_USER`, a frota convida `FLEET_MANAGER`; outro nível dá `422` e o e-mail repetido dá `409`. A pessoa fica
  criada na mesma empresa e o Keycloak envia-lhe o link para confirmar o e-mail e definir a senha (não usa
  `account_invite`).
- `POST /api/v1/organizations/current/members/{id}/deactivate`: suspende a pessoa (sem acesso, `401 account_suspended`)
  e termina as sessões. A própria conta e o último administrador dão `422`; uma pessoa de outra empresa dá `404`.
- Só `AGENCY_ADMIN` e `FLEET_MANAGER`, com o segundo fator quando ativo; a conta bloqueada só consulta.
- O `AGENCY_USER` já não chega às rotas de dados da empresa, IBAN e documentos (lista de papéis em cada rota); as de
  plano, pagamentos e marca branca ainda não existem e terão de o excluir da mesma forma.
- Falta: reativar uma pessoa desativada, cancelar ou reenviar o convite, e o front passar a este contrato.

---

# T-02 · Agência

### T-02.01 · Lista de campanhas
> **Como** agência, **quero** ver todas as minhas campanhas **para** encontrar e abrir cada uma.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `AGENCY_ADMIN`, `AGENCY_USER` | `/agency/campaigns` · Web | P1 | ✅ | T-02.02 |

**Origem:** US-07.01 (lista dos rascunhos e das campanhas)

**O que a tela faz**
- Lista com filtros por estado (rascunho, abertas, em instalação, ativas, terminadas, canceladas), por marca e
  por período, mais pesquisa e paginação.
- Cada linha mostra a marca, o título, as datas, o estado e as vagas (reservadas / total).
- Botões **Nova campanha** e **Abrir**.

**Critérios de aceitação**
1. A agência só vê as próprias campanhas.
2. Os filtros e a paginação funcionam pela API.

**Estado do back-end:** feito (15/12/2026): `GET /api/v1/campaigns` com filtros por estado (vários), marca, período e
pesquisa (título ou marca) e paginação, tudo na consulta SQL; só as campanhas da conta da sessão. Fora do card: os
indicadores do topo da tela (`GET /api/v1/agency/overview`: no-show, preenchimento, carros a rodar e km), que dependem
das participações e do GPS.

---

### T-02.02 · Formulário da campanha (criar, editar, sugestão de preço, publicar)
> **Como** agência, **quero** criar a campanha com todos os dados, ver um preço sugerido e publicá-la **para**
> que frotas e motoristas elegíveis participem.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `AGENCY_ADMIN`, `AGENCY_USER` | `/agency/campaigns/new`, `/agency/campaigns/:id/edit` · Web | P1 | 🟡 | T-02.05, T-02.12, T-08.11 |

**Origem:** US-07.01, US-07.02, US-07.03, US-07.05 (+ PA-02)

> **Tela grande:** pode ser entregue em duas partes, (a) o rascunho com a sugestão de preço e (b) a publicação.

**Campos**
- **Marca:** da lista de clientes, ou a própria agência se for marca direta. Também o título e o logótipo.
- **Valor por carro por mês, sem IVA.**
- **Plano de pagamento:** único (numa data) ou mensal (num dia fixo do mês).
- **Período:** início e fim.
- **Zonas**, cada uma com a sua quantidade de carros. Uma zona pode ser:
  - um distrito, com concelhos excluídos;
  - um concelho;
  - o país inteiro.
  - O total de vagas é a soma das zonas.
- **Categorias:** Standard, Green, Plus e Premium. Sem a função "Categorias" no plano, só Standard.
- **Público:** frotas e independentes, só frotas ou só independentes.
- **Locais de aplicação:**
  - portas dianteiras e portas traseiras;
  - guarda-lamas dianteiros;
  - tejadilho;
  - para-brisas e vidro traseiro;
  - interior, indicando que itens.
- **Vinil:** tamanho S, M ou L. Também os km mínimos por dia, opcionais.
- **Instalação:** data, hora e morada.
- **Remoção:** data, hora e morada, opcionais.
- **Padrões da empresa** (T-02.12), que vêm preenchidos e podem ser alterados aqui:
  - remoção pelo instalador;
  - regras de instalação;
  - política de danos;
  - prazo de reclamação.
- **Condições específicas:** texto livre.

**Sugestão de preço (P2)**
- **Fórmula:** `base da categoria × fator da cidade × fator dos locais × fator do tamanho × meses × (1 − desconto)`.
  - Os valores de cada fator são configurados em T-08.11.
  - Com várias categorias, vale a mais cara.
  - Com várias zonas, vale a cidade com o maior fator.
- **Mostra:** o detalhe do cálculo, o total por carro, o total dos participantes e o custo de gestão da Via Media.

**Publicar**
- Só agências e marcas validadas podem publicar.
- Ao publicar:
  - os termos ficam congelados no **snapshot do contrato**, com hash SHA-256;
  - o preço do plano em vigor fica fixo na campanha;
  - a campanha passa a `OPEN` e dispara a divulgação (PA-02).
- Depois de publicada, os termos não mudam (❓ P4, US-07.05). *Padrão:* não pode alterar; a agência cancela e
  cria outra.

**Critérios de aceitação**
1. Dado zonas que somam 30 carros, então a campanha fica com 30 vagas.
2. Dado uma data de instalação depois do início, ou um fim antes do início, então é recusado.
3. Dado um rascunho, então não é visível para frotas e motoristas.
4. Dado a publicação, então o snapshot e o hash ficam guardados e não podem ser alterados.
5. Dado uma mudança de plano da agência depois da publicação, então esta campanha mantém o preço congelado.
6. Dado Standard, Lisboa, portas dianteiras e traseiras, tamanho M e 3 meses, então a sugestão segue a fórmula e
   mostra o detalhe.

**❓ P4** A Via Media aprova a campanha antes? O valor é único por campanha? *Padrão:* sem aprovação; valor único.

**Estado do back-end:** parte feita (15/12/2026): (a) rascunho com a sugestão de preço e (b) publicação.
`POST /api/v1/pricing/quote`, `POST /api/v1/campaigns`, `PUT`/`GET /api/v1/campaigns/{id}` e
`POST /api/v1/campaigns/{id}/publish` (snapshot em `campaign_contract` com SHA-256, imutável pela V22; plano congelado;
`OPEN`). Sem aprovação da Via Media e com um valor único por campanha (padrão da ❓ P4). Falta: a divulgação ao publicar
(PA-02). Os clientes (`GET /api/v1/agency/clients`) estão feitos em T-02.05.

---

### T-02.03 · Painel da campanha
> **Como** agência, **quero** ver o detalhe de cada campanha e agir quando algo corre mal.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `AGENCY_ADMIN`, `AGENCY_USER` | `/agency/campaigns/:id` · Web | P1 | ✅ | T-02.02, T-04.02 |

**Origem:** US-14.02, US-08.05, US-07.06, US-11.04 (vista da agência), US-13.02 (mapa), US-17.03 (+ PA-01)

**O que a tela mostra**
- **Estado e datas** da campanha.
- **Vagas** por zona: reservadas, confirmadas, instaladas e ativas.
- **Funil:** avisados → ofertas → aceites → atribuídos.
- **Carros:** matrícula, categoria, zona e estado de cada um, **nunca** o nome ou o contacto do motorista.
- **Confirmações** e carros sem resposta.
- **Km por matrícula** e **mapa** (só com a função "Km" no plano).
- **Fotos** por matrícula.
- **Danos:** só a agência os vê.
- **Incidentes:** carro "em incidente".
- **Atividade, contrato** (snapshot) e **recibos em ZIP**.
- Link para o **relatório final** (T-02.04).

**Ações**
- **Retirar carro sem resposta** (P3): o carro está `AWAITING_CONFIRMATION`; a vaga reabre e o participante é
  avisado.
- **Cancelar campanha** (P2): de `DRAFT` até `INSTALLING`, com motivo obrigatório.
  - Todas as reservas são libertadas e os participantes avisados.
  - Não há cobrança do plano.

**Critérios de aceitação**
1. Dado uma campanha `ACTIVE`, quando tento cancelar, então é recusado.
2. Dado o cancelamento, então todos os carros reservados ficam livres para outras campanhas.
3. Dado um plano sem "Km", então não vejo km nem mapa, e vejo o aviso de que a função pertence a outro plano.
4. A resposta da API não contém nome nem contacto de motoristas.

**Estado do back-end:** feito (15/12/2026): `GET /api/v1/campaigns/{id}/dashboard` (estado e datas, contrato, vagas
por zona, funil, confirmações, km por dia e por matrícula, danos, incidentes, atividade e recibos),
`GET .../vehicles` (filtros por estado e matrícula), `GET .../photos?plate=`, `GET .../positions` (última posição
com 1 h de atraso), `GET .../receipts/archive` (ZIP com nomes neutros), `POST .../vehicles/{campaignVehicleId}/release`
(retirar carro sem resposta, P3) e `POST .../cancel` (motivo obrigatório, P2; migration V23 com `cancel_reason`). Sem
a função Quilómetros no plano: km a zero, aviso em `kmTrackingNotice` e mapa recusado (`422`). Em `INSTALLING` só
cancela sem carros instalados; `FINAL_CONFIRMED → RELEASED` passou a ser permitido. Falta, de outros cards: os
«avisados» do funil ficam `null` até a divulgação (PA-02) registar quem foi avisado; os dados reais de carros, km e
fotos chegam com T-04.02, T-07.x e o GPS; cópias das fotos sem metadados ficam para a vista da marca (US-13.03).

---

### T-02.04 · Relatório final
> **Como** agência ou marca, **quero** um relatório final da campanha **para** apresentar os resultados.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Agência, marca | `/agency/campaigns/:id/report`, `/brand/campaigns/:id/report` · Web | P2 | ✅ | T-02.03, PA-04 |

**Origem:** US-12.04

**O que a tela faz**
- Só fica disponível quando todos os carros estão concluídos.
- **Conteúdo:**
  - carros contratados, instalados e ativos, e as matrículas;
  - fotos da instalação e datas;
  - km totais e por matrícula;
  - concelhos percorridos (agregados) e dias de campanha;
  - no-shows e incidentes.
- Exporta em **PDF** com a marca branca da agência.
- **Versão da marca:** sem frotas, motoristas nem valores dos participantes.

**Critérios de aceitação**
1. Dado um carro ainda não concluído, então o relatório não está disponível.
2. Dado a versão da marca, então nenhum dado de frota, motorista ou valor aparece, nem na API.

**Estado do back-end:** feito (15/12/2026): `GET /api/v1/campaigns/{id}/report` para `AGENCY_ADMIN`/`AGENCY_USER` da
agência dona e `ADVERTISER_USER` da marca da campanha (outra conta: `404`). Só responde com pelo menos um carro instalado
e todos os carros num estado final (`COMPLETED`, `RELEASED`, `NO_SHOW`, `REJECTED_DAMAGE`); senão `422`. Traz carros
contratados, instalados, concluídos e no-shows, as matrículas com as fotos de fim de instalação (link temporário) e as
datas, km totais e por matrícula, concelhos percorridos (agregados de `campaign_vehicle_km_municipality`), dias de
campanha, incidentes (sem descrição) e a marca branca da agência (logótipo e cores). A versão da marca não traz o valor
mensal (`campaign.monthlyAmount` nem aparece); nenhuma versão traz frotas nem motoristas. Sem a função Quilómetros no
plano da agência: km a zero, sem concelhos e aviso em `kmTrackingNotice`. Sem migration. O PDF é gerado pelo front
(impressão do navegador). Falta, de outros cards: dados reais de carros, fotos e km chegam com T-04.02, T-07.x e o GPS
(PA-04); a configuração da marca branca é do T-02.12; a vista da marca (US-13.01) ainda não confirma se a marca foi
validada pela Via Media.

---

### T-02.05 · Clientes (marcas)
> **Como** agência, **quero** registar as marcas para quem trabalho **para** criar campanhas em nome delas.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `AGENCY_ADMIN`, `AGENCY_USER` | `/agency/clients` · Web (oculto para marca direta) | P1 | ✅ | T-00.04 |

**Origem:** US-06.01

**O que a tela faz**
- **Lista** de clientes com o estado de validação de cada um.
- **Registar marca:** nome, NIF e e-mail.

**Regras**
- A marca nasce pendente de validação, mas a agência **já pode** criar campanhas para ela.
- O utilizador da marca recebe o convite de ativação.
- A marca só acede à sua área depois de validada (T-08.02).

**Critérios de aceitação**
1. Dado uma marca registada, então aparece na lista e na fila de T-08.02.
2. Dado uma marca não validada, quando o utilizador dela entra, então vê o aviso de validação pendente (T-00.05).

**Estado do back-end:** feito (19/12/2026). `GET /api/v1/agency/clients` (página com pesquisa `q`, filtro `approval`,
ordenada pelo nome, com `campaigns`), `POST /api/v1/agency/clients` (marca `PENDING` e utilizador `ADVERTISER_USER`
com o convite de ativação do Keycloak; publica `ClientBrandRegisteredEvent`) e `PUT /api/v1/agency/clients/{id}`
(nome, morada e contacto; o NIF e o e-mail não mudam). Sem migration (o esquema de V3 já cobre). A marca direta não
regista clientes (`422`). Falta: a fila de validação e a aprovação (T-08.02), o envio do aviso à Operações quando a
RNF-09 existir (o evento já é publicado), o IBAN e o logótipo da marca (não pedidos pelo card) e bloquear a área da
marca até ser validada (hoje o `/me` traz `approval: PENDING` e o front mostra o aviso).

---

### T-02.06 · Instaladores
> **Como** agência, **quero** registar os instaladores pelo NIF **para** que vejam os carros das minhas campanhas.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `AGENCY_ADMIN`, `AGENCY_USER` | `/agency/installers` · Web | P1 | ✅ | T-00.04 |

**Origem:** US-06.02, US-10.06

**O que a tela faz**
- **Lista** dos instaladores ligados à agência.
- **Registar instalador** com pesquisa pelo NIF:
  - se o instalador já existe, por trabalhar para outra agência, é só ligado a esta;
  - se não existe, é criado e recebe o convite de ativação.
- Remover a ligação de um instalador à agência.

**Regras**
- O instalador nunca se regista sozinho.
- Só vê as agências e marcas que o registaram.
- O pagamento do instalador acontece **fora da plataforma** (❓ P7; *padrão:* a agência paga).

**Critérios de aceitação**
1. Dado um instalador ligado à agência A, quando a agência B o regista pelo NIF, então fica ligado às duas e cada
   uma só vê as próprias campanhas dele.

**Estado do back-end:** feito (19/12/2026). `GET /api/v1/agency/installers` (ligados e convites por aceitar),
`GET /api/v1/agency/installers/lookup?nif=`, `POST /api/v1/agency/installers` (liga o instalador que já existe ou cria
o convite `INSTALLER` de 7 dias, aceite em `/api/v1/account-invites/{token}/accept`, que cria a empresa já ligada) e
`DELETE /api/v1/agency/installers/{id}` (remove só a ligação). Exige a função `INSTALLERS` no plano. Sem migration
(V3/V4 já têm `organization_installer` e `account_invite.agency_org_id`). Falta: enviar por e-mail o link do convite e
avisar o instalador ligado quando a RNF-09 existir (os eventos já são publicados), cancelar e reenviar convites, e a
vista do instalador só com as campanhas das agências que o registaram (T-06.x).

---

### T-02.07 · Inventário potencial
> **Como** agência, **quero** ver quantos carros existem por região e categoria **para** vender campanhas antes
> de as criar.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `AGENCY_ADMIN`, `AGENCY_USER` | `/agency/inventory` · Web | P3 | ✅ | T-05.02 |

**Origem:** US-14.03

**O que a tela faz**
- Mostra a contagem de carros `ACTIVE` de contas aprovadas por distrito, concelho e categoria.
- Mostra os km históricos por zona.
- **Nunca** mostra matrículas.

**Estado do back-end:** `GET /api/v1/inventory?district=&category=` (carros `ACTIVE` de contas aprovadas por distrito,
concelho e categoria; um carro conta em cada categoria) e `GET /api/v1/inventory/km-average` (km das participações com
km registados, pela origem do carro e pela categoria; com `participations` para a média). Só `AGENCY_ADMIN` e
`AGENCY_USER`, só agregados, sem matrículas. Sem migration (usa `vehicle`, `vehicle_category` e
`campaign_vehicle_km_daily`). Os números dependem dos carros ficarem `ACTIVE` (T-05.02, ainda 🟡) e do registo de km
pelo GPS do app (T-06.02).

---

### T-02.08 · Painel geral da agência
> **Como** agência, **quero** ver os números de todas as minhas campanhas **para** gerir a operação.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `AGENCY_ADMIN`, `AGENCY_USER` | `/agency` (página inicial) · Web | P2 | ✅ | T-02.03 |

**Origem:** US-14.01

**O que a tela mostra**
- Taxa de no-show e tempo médio para preencher as vagas.
- Carros ativos e km totais.
- Campanhas que precisam de atenção: vagas por preencher, carros sem resposta e incidentes.

**Estado do back-end:** feito (20/12/2026): `GET /api/v1/agency/overview` com `noShowRate` (no-shows entre os carros
que tinham de aparecer na instalação), `avgFillHours` (publicação → preenchida), `activeVehicles`, `kmTotal` (a zero
sem a função Quilómetros, `kmTracking`) e `attention` (campanhas em curso com vagas por preencher, carros sem resposta
ou incidentes abertos). Só as campanhas da agência da sessão. Sem migration. Os números reais dependem dos fluxos de
confirmação, instalação e km (T-04.x, T-06.x).

---

### T-02.09 · Pagamentos a receber (da marca)
> **Como** agência, **quero** registar quanto e quando cada marca me paga **para** acompanhar o recebimento.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `AGENCY_ADMIN` | `/agency/payments/receive` · Web | P3 | ✅ | T-02.05 |

**Origem:** US-16.01 (lado da agência) (+ PA-08)

**O que a tela faz**
- Lista os pagamentos que cada marca deve, por campanha.
- Permite indicar o valor e a data de cada pagamento esperado.
- Mostra o estado: `PENDING`, `PAID` (com o comprovativo que a marca enviou) ou `OVERDUE`.
- O dinheiro **não passa pela plataforma**: é só registo.

**Estado do back-end:** feito (24/12/2026): ao publicar uma campanha para uma marca cliente nasce o pagamento
`BRAND_TO_AGENCY` (valor 0 por indicar, data da instalação); a V24 cria-o nas campanhas já publicadas.
`GET /api/v1/agency/payments` (`toReceive`, `toPlatform`, `campaigns`), `PUT /api/v1/agency/receivables/{id}` (valor e
data, a marca é avisada) e `POST /api/v1/agency/receivables/{id}/mark-paid` (repetir não duplica), só `AGENCY_ADMIN`
e só das campanhas da agência (o resto dá 404). Job diário passa a `OVERDUE` no dia seguinte à data (PA-08). Campanha
cancelada: o pagamento por pagar sai da lista, não passa a `OVERDUE` e não bloqueia o encerramento da conta (o pago fica). Falta:
lembretes à marca 3 dias antes e no dia, e o lado da marca com comprovativo (T-03.03). `direct` e `payDone`: feitos
na T-02.10.

---

### T-02.10 · Pagamentos a pagar
> **Como** agência, **quero** ver e pagar o que devo à Via Media e, no pacote "só plataforma", pagar
> diretamente aos participantes.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `AGENCY_ADMIN` | `/agency/payments/pay` · Web | P1 | ✅ | T-04.04, PA-05, PA-06 |

**Origem:** US-16.02, US-16.03 (lado da agência), US-15.03 e US-15.05 (pacote "só plataforma"), US-15.06

**O que a tela faz**
- **À Via Media (pacote "com pagamentos")**
  - Prestações com o valor dos participantes (soma, com IVA) e a data de cada uma.
  - A agência dá baixa com o comprovativo e a prestação fica logo recebida.
  - Lembretes e aviso de atraso.
- **Plano:** faturas da Via Media (preço congelado × carros ativos), com baixa por comprovativo.
- **Pacote "só plataforma"**
  - A agência confere os recibos dos participantes, como em T-08.09.
  - Paga diretamente aos participantes.
  - Gera o SEPA XML, se o plano tiver a função "Pagamentos em lote".
- **Comprovativos:** todos os da agência, por fluxo e por campanha, e os recibos em ZIP.

**Critérios de aceitação**
1. Dado a baixa de uma prestação pela agência, então as prestações correspondentes dos participantes ficam
   "prontas a pagar" em T-08.09.

**Estado do back-end:** feito (24/12/2026, sobre T-02.09 e T-04.04, ainda por juntar à `master`). V25. Job diário
(`AgencyPayablesJob`): nas campanhas `ACTIVE`/`REMOVING`/`COMPLETED` com carros, gera as prestações à Via Media
(pacote "com pagamentos": soma dos participantes com IVA, PA-05) e as faturas do plano (preço congelado × carros ×
meses, PA-06), nas datas das prestações dos participantes, e avisa 2 dias antes, no dia e em atraso. `GET
/api/v1/agency/payments` passa a trazer `direct`, `planCharges` e `payDone`. Baixa com comprovativo:
`POST …/platform-payments/{id}/mark-paid` (os recibos dessa prestação ficam `fundsReceived`, prontos a pagar em
T-08.09) e `POST …/plan-charges/{id}/mark-paid`. Pacote "só plataforma": `GET …/receipts`,
`POST …/payments/{id}/decision` (`OK`, `PAY`, `REJECT` com motivo), `POST …/payments/batch-paid` e
`GET …/payment-file` (SEPA `pain.001.001.03`, só com "Pagamentos em lote"; gerar conta como pago; o mesmo lote inteiro
devolve o mesmo ficheiro, só parte dele dá 422). Só `AGENCY_ADMIN`;
o que não é da agência dá 404. Exceção de privacidade decidida: nestas campanhas a agência vê o nome e o IBAN de quem
recebe, nunca contactos nem os motoristas da frota. Recibos em ZIP: o do painel (T-02.03). Falta: abrir a conversa em
Problemas ao recusar um recibo (T-01.03 só aceita recibos `REJECTED`, e a recusa da T-04.04 volta a
`AWAITING_INVOICE`); o lado da Via Media (T-08.08, T-08.09); `Idempotency-Key` guardado (a repetição é segura pelo
estado, como nos outros pagamentos).

---

### T-02.11 · O meu plano
> **Como** agência, **quero** ver o meu plano e o que ele não inclui **para** saber o que ganho ao mudar.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `AGENCY_ADMIN` | `/agency/plan` · Web | P2 | 🟡 | T-08.11 |

**Origem:** US-17.03

**O que a tela faz**
- Mostra o plano atual, o preço por carro por mês e as funções incluídas.
- Compara com os outros planos.
- Define o **componente de bloqueio** que as outras telas usam quando uma função não está no plano: esconde a
  função e mostra "disponível no plano X".

**Critérios de aceitação**
1. Dado um plano sem "Km", então em todas as telas os km e o mapa ficam ocultos, com o aviso de que a função
   pertence a outro plano, e a API não os devolve.

---

### T-02.12 · Padrões da empresa e marca branca
> **Como** administrador da agência, **quero** definir os padrões das campanhas e a minha identidade visual.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `AGENCY_ADMIN` | `/agency/settings` · Web | P2 (marca branca P3) | ⬜ | T-01.05 |

**Origem:** US-06.03, US-06.04

**O que a tela faz**
- **Padrões das campanhas:**
  - remoção pelo instalador (sim ou não) e condições da remoção;
  - prazo de reclamação após a remoção, em dias;
  - política de danos: "não aplicar em áreas com dano" ou "o instalador avalia cada caso".
- **Marca branca:** logótipo (PNG ou SVG) e cor principal. São aplicados:
  - na área da agência;
  - na área das marcas clientes;
  - no relatório final.

**Critérios de aceitação**
1. Dado padrões definidos, então uma campanha nova vem preenchida com eles e pode alterá-los.

---

# T-03 · Marca (anunciante)

### T-03.01 · As minhas campanhas
> **Como** marca, **quero** ver as minhas campanhas **para** escolher qual acompanhar.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `ADVERTISER_USER` | `/brand/campaigns` · Web | P2 | ⬜ | T-02.02 |

**Origem:** US-13.01

**O que a tela faz**
- Lista as campanhas da marca com os filtros "em curso", "ativas" e "terminadas".
- Usa a marca branca da agência.
- Só fica disponível depois de a Via Media validar a marca.

---

### T-03.02 · Acompanhar a campanha
> **Como** marca, **quero** acompanhar a execução da campanha **para** confirmar que está a acontecer.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `ADVERTISER_USER` | `/brand/campaigns/:id` · Web | P2 | ⬜ | T-02.03, PA-04 |

**Origem:** US-13.01, US-13.02, US-13.03 (+ PA-07 avisos à marca, US-13.04)

**O que a tela mostra** (só leitura)
- Datas de início e de conclusão, e os dias restantes.
- **Vagas:** contratadas, confirmadas, instaladas, ativas e pendentes.
- No-shows.
- Km por matrícula e o total, e as cidades percorridas.
- **Mapa:** posição com **1 h de atraso** e **sem identificar o motorista**.
- **Fotos** depois da instalação, por matrícula, em cópias **sem metadados**.

**Não mostra:** contrato, frotas, motoristas, valores pagos aos participantes nem a margem da Via Media.

**Critérios de aceitação**
1. A resposta da API para a marca não contém nenhum desses dados.
2. A posição no mapa tem sempre pelo menos 1 h de atraso.

**❓ P8** A marca vê a matrícula e o trajeto? *Padrão:* vê a matrícula e os km, sem trajeto.

---

### T-03.03 · Pagamentos à agência
> **Como** marca, **quero** ver o que devo à agência e marcar como pago **para** manter o registo em dia.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `ADVERTISER_USER` | `/brand/payments/pay` · Web | P3 | 🟡 | T-02.09 |

**Origem:** US-16.01 (lado da marca)

**O que a tela faz**
- Lista os pagamentos com o valor, a data e o estado.
- Permite **marcar como pago** com o comprovativo da transferência.
- A marca recebe lembretes 3 dias antes e no dia.

---

# T-04 · Participante (frota e motorista independente)

> As mesmas telas servem a **frota** (web, gestor) e o **motorista independente** (app). O independente
> participa sempre com o próprio carro.

### T-04.01 · Campanhas disponíveis
> **Como** frota ou independente, **quero** ver as campanhas para as quais tenho carros elegíveis **para**
> escolher em quais participar.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `FLEET_MANAGER`, `INDEPENDENT_DRIVER` | `/fleet/campaigns`, `/driver/campaigns` · Web e app | P1 | ⬜ | T-02.02, PA-02 |

**Origem:** US-08.01, US-07.04 (regra de quem vê), US-09.02 (vagas reabertas)

**O que a tela faz**
- **Abas:** "Disponíveis" e "Em que participo".
- **Cada campanha mostra:**
  - a agência e a marca;
  - o valor por carro por mês, e o valor com IVA a receber quando se aplica;
  - o período e as zonas, com as vagas livres por zona;
  - o local e a data da instalação e da remoção;
  - os locais de aplicação;
  - as condições e a política de danos;
  - **quantos carros meus são elegíveis**.

**Regras**
- Só aparecem as campanhas abertas com carros elegíveis e as campanhas em que já participo.
- Isto é filtrado pela API, nunca só pela tela.

**Critérios de aceitação**
1. Dado uma campanha só para frotas, então um independente não a vê.
2. Dado um carro reservado noutra campanha com período sobreposto, então não conta como elegível.

---

### T-04.02 · Participar (oferta, termos, matrículas e reserva)
> **Como** frota ou independente, **quero** aceitar as condições e indicar os carros **para** reservar as vagas.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `FLEET_MANAGER`, `INDEPENDENT_DRIVER` | Fluxo a partir de T-04.01 · Web e app | P1 | 🟡 | T-04.01, T-05.02 |

**Origem:** US-08.02, US-08.03 (incluir carros de independentes associados)

**Passos**
1. **Oferta:** quantos carros disponibilizo.
2. **Aceite dos termos.**
3. **Indicação das matrículas:** com pesquisa e "selecionar tudo". O independente tem o próprio carro já
   indicado.
4. **Reserva:** cada carro fica `RESERVED`.

**Back-end**
- Os passos 2 a 4 são **uma só transação**: ou fica tudo gravado, ou nada.
- O aceite guarda o hash do snapshot, a versão, o IP, o aparelho, quem aceitou e quando.
- **Sem overbooking**, mesmo com pedidos ao mesmo tempo. A reserva é recusada se:
  - os termos não estiverem aceites;
  - houver mais matrículas do que as oferecidas, ou matrículas repetidas;
  - a campanha não estiver `OPEN`;
  - faltarem vagas no total ou na zona do carro;
  - o carro não for da conta;
  - o carro não estiver `ACTIVE`;
  - o carro não tiver a categoria pedida;
  - o carro estiver fora da zona;
  - o carro já estiver reservado noutra campanha com período sobreposto.
- **Carro de um independente associado (P3):** não é reservado logo. Segue como convite ao independente
  (T-06.01); quando ele aceita, entra na participação da frota.

**Critérios de aceitação**
1. Dado 2 frotas a reservar a última vaga ao mesmo tempo, então só uma consegue.
2. Dado 50 vagas no Porto, quando indico carros de Lisboa, então são recusados.
3. Dado um erro em qualquer carro, então nenhum carro fica reservado.

**❓ P5** O aceite é um clique registado ou uma assinatura digital? As vagas são por ordem de chegada?
*Padrão:* clique registado; primeiro a chegar.

---

### T-04.03 · A minha participação (confirmações, desistências, incidentes, reclamações)
> **Como** frota ou independente, **quero** gerir os meus carros numa campanha **para** confirmar, desistir ou
> comunicar problemas.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `FLEET_MANAGER`, `INDEPENDENT_DRIVER` | `/fleet/campaigns/:id`, `/driver/campaigns/:id` · Web e app | P1 | ⬜ | T-04.02, RNF-07 |

**Origem:** US-09.01 (responder à confirmação), US-08.04, US-11.04, US-11.05, US-12.03 (+ PA-03)

**O que a tela mostra:** cada carro com o estado, as datas, o local e a hora da instalação e da remoção.

**Ações**
- **Confirmar presença (P1)**, 72 h antes da instalação, com o lembrete da regra de danos:
  - "Sim": o carro fica `CONFIRMED`.
  - "Não": a vaga é libertada.
  - Carros de frota ficam confirmados logo que o gestor os indica.
  - Se o plano da agência não tiver a função "No-show", não há confirmação.
- **Desistir antes da instalação (P2):** motivo com pelo menos 10 caracteres.
  - A vaga é reaberta e a campanha volta a `OPEN`.
  - A desistência vai para análise em T-08.12.
- **Comunicar incidente (P2):** acidente, dano no vinil, substituição do carro, imobilização, avaria ou outro.
  - Descrição e fotos pela câmara (RNF-07); o carro passa a `INCIDENT`.
  - A agência é avisada.
- **Desistir durante a campanha (P2):** motivo com pelo menos 10 caracteres e mais **um** de:
  - um comprovativo;
  - uma declaração com pelo menos 20 caracteres.
  - O carro passa a `INCIDENT` e o caso vai para análise da Via Media.
- **Reclamar de danos após a remoção (P2):** só dentro do prazo de reclamação.
  - Descrição e fotos pela câmara.
  - Comparação com as fotos antes da instalação e depois da remoção.

**Critérios de aceitação**
1. Dado a resposta "sim", então o carro fica `CONFIRMED`.
2. Dado uma desistência durante a campanha sem comprovativo nem declaração, então é recusada.
3. Dado o prazo de reclamação já passado, então o botão de reclamar não aparece e a API recusa.

**❓ P6 / P11** As confirmações são às 72 h, 48 h e 24 h? Há penalidades? *Padrão:* 72 h / 48 h / 24 h; só a
reputação desce.

---

### T-04.04 · Pagamentos a receber
> **Como** frota ou independente, **quero** ver as prestações e pedir o pagamento enviando o recibo **para**
> receber pela campanha.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `FLEET_MANAGER`, `INDEPENDENT_DRIVER` | `/fleet/payments/receive`, `/driver/payments` · Web e app | P1 | 🟡 | T-07.02, PA-05, RNF-07 |

**Origem:** US-15.01 (ver as prestações), US-15.02, US-15.06 (comprovativos do lado de quem recebe) (+ PA-05)

**O que a tela faz**
- **Abas:** "A receber" e "Recebidos".
- **Cada prestação mostra:** a data e o valor sem IVA e com IVA, conforme o regime:
  - frota: fatura-recibo com +23%;
  - independente em regime normal: recibo verde com +23%;
  - independente isento: sem IVA.
- **Pedir pagamento:**
  - envia o recibo verde ou a fatura-recibo, com o valor certo e o NIF de quem paga;
  - envia **fotos atuais de cada lado com o vinil**, pela câmara (RNF-07).
- **Estados:** `REQUESTED` → `AWAITING_INVOICE` → `INVOICE_UPLOADED` → `INVOICE_VALID` → `APPROVED` → `PAID`.
  - `REJECTED`: o participante reenvia no mesmo pedido.
  - `FAILED`: volta a `APPROVED`.
- **Comprovativos de pagamento recebidos.**
- Uma conta bloqueada continua a ver o que tem a receber.

**Condições para pedir o pagamento**
- Ter pelo menos um carro instalado.
- A campanha estar ativa, em remoção ou concluída.
- Ter o **IBAN validado**.
- A data da prestação já ter chegado.

**Critérios de aceitação**
1. Dado uma campanha de €70/mês, então o independente isento vê €70 e a frota vê €86,10 por carro.
2. Dado um IBAN não validado, então o pedido é recusado com o motivo.
3. Dado uma prestação futura, então o pedido é recusado.

**❓ P2 ⚖️ / P9** Em nome de quem é emitido o recibo? Há retenção de IRS? *Padrão:* em nome de quem paga, sem
retenção; pedido nas datas fixas, com fotos atuais.

**Estado do back-end:** em parte (24/12/2026). Feito: `GET /api/v1/payout-requests` (pedidos com carros, linha do
tempo e documento), `GET …/eligibility` (próxima prestação calculada do plano da campanha: única ou uma por mês, PA-05;
motivos quando não pode), `GET …/campaigns` e `POST /api/v1/payout-requests` (`campaignId`, `invoiceFileId`,
`invoiceNumber`): frota com fatura-recibo +23%, independente com recibo verde (+23% salvo isento), sem retenção (❓
P2/P9). Recusa sem carro instalado, campanha não ativa, sem IBAN validado ou prestação futura (422 com o motivo).
Repetir com o mesmo ficheiro não duplica; recibo recusado (volta a `AWAITING_INVOICE`) reenvia-se no mesmo pedido,
com o valor e os carros originais. Linha do tempo com ordem estável no mesmo instante. Avisa quem confere (agência ou
Financeiro). Falta: as fotos atuais pela câmara (RNF-07, ainda só modelo), a instalação real que põe os carros em
`INSTALLED` (T-07.02) e os comprovativos dos pagamentos da Via Media (T-08.09). Feito na T-02.10: as prestações da
agência à Via Media (PA-05) e o comprovativo do pagamento feito pela agência, que o participante já consegue abrir.

---

# T-05 · Frota (gestor)

### T-05.01 · Painel da frota
> **Como** gestor da frota, **quero** ver o resumo da minha operação **para** saber o que precisa de atenção.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `FLEET_MANAGER` | `/fleet` · Web | P2 | ⬜ | T-05.02, T-04.03 |

**Origem:** US-21.04 (ver a própria reputação), resumo de E03, E04, E08 e E15

**O que a tela mostra**
- Carros ativos, com documentos pendentes e em campanha.
- Confirmações por responder e pagamentos a pedir.
- Alertas.
- A **reputação** da conta.

---

### T-05.02 · Veículos
> **Como** frota ou independente, **quero** registar e gerir os meus carros **para** participar em campanhas.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `FLEET_MANAGER` (o independente usa o mesmo formulário em T-06.03) | `/fleet/vehicles` · Web | P1 | 🟡 | T-01.05, RNF-08 |

**Origem:** US-04.01, US-04.03, US-04.04, US-05.01 (documentos do veículo), US-03.03 (atribuir motorista)

**O que a tela faz**
- **Lista** com filtros: ativo ou documentos pendentes, livre ou em campanha, e pesquisa pela matrícula.
- **Registar veículo:**
  - matrícula `XX-XX-XX`, única na plataforma;
  - marca e modelo, da lista de modelos aceites e com pesquisa;
  - ano e tipo de carroçaria;
  - distrito e concelho de origem;
  - zona habitual;
  - certificado de matrícula, frente e verso.
- **Categorias automáticas** (Standard, Green, Plus, Premium), conforme a marca, o modelo e o ano. Um carro pode
  ter várias.
- **Pedir a inclusão de um modelo (P2)** que não está na lista. A Via Media decide em T-08.06.
- **Atribuir motorista:** um motorista por carro. A troca fica registada por período.

**Regras**
- Idade máxima de **8 anos**, ou 6 anos na categoria Black.
- Estados: `PENDING_DOCS` → `ACTIVE` (todos os documentos aprovados, automaticamente) → `SUSPENDED`.

**Critérios de aceitação**
1. Dado uma matrícula já registada, então é recusada.
2. Dado um carro acima da idade máxima, então é recusado com o motivo.
3. Dado um elétrico elegível para Comfort, então fica Standard, Green e Premium.
4. Dado um motorista já atribuído a outro carro, quando o atribuo a este, então sai do anterior.

---

### T-05.03 · Motoristas
> **Como** gestor da frota, **quero** registar, convidar e gerir os meus motoristas **para** os ligar aos carros.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `FLEET_MANAGER` | `/fleet/drivers` · Web | P1 | ⬜ | T-05.02, T-00.04 |

**Origem:** US-03.01, US-03.02, US-03.04, US-03.06, US-03.07, US-02.06 (a frota valida o IBAN do motorista com carro próprio)

**O que a tela faz**
- **Lista** com filtros: com veículo, sem veículo e carro próprio.
- **Registar motorista (P1):** nome, e-mail, telefone, NIF e se tem carro próprio. Recebe o link de ativação.
- **Convidar por link (P2):** o link vale 7 dias e tem uso limitado. Pode ser enviado por e-mail ou copiado para
  o WhatsApp.
- **Editar e desligar (P2):**
  - o motorista desligado perde o acesso e o carro fica sem motorista;
  - se o carro estava em campanha, a frota é avisada.
- **Validar o IBAN** de um motorista com carro próprio.
- **Transferir entre frotas (P3):**
  - a frota convida pelo NIF e o motorista aceita no app;
  - só depois de aceitar o contacto fica visível;
  - com carro em campanha, só vale no fim da campanha.
- **Associar um independente (P3):** ele aceita no app e continua independente.

**Critérios de aceitação**
1. Dado um motorista registado, então recebe o e-mail e aparece na lista.
2. Dado um NIF com conta noutra frota, então vejo **só o nome** e o caminho é o convite de transferência.
3. Dado um link expirado, então o registo é recusado.

---

### T-05.04 · Importar veículos por CSV
> **Como** gestor de frota grande, **quero** importar os carros de uma planilha **para** não os registar um a um.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `FLEET_MANAGER` | Janela na tela de Veículos · Web | P3 | ⬜ | T-05.02 |

**Origem:** US-04.02

**O que a tela faz**
- Permite descarregar o modelo de CSV, com as colunas matrícula, marca, modelo, ano, carroçaria, distrito e
  concelho.
- No envio, as linhas válidas entram e as inválidas voltam num relatório com o erro de cada linha.
- Os documentos são enviados depois, carro a carro.

**Critérios de aceitação**
1. Dado 10 linhas com 2 erradas, então 8 entram e recebo o relatório das 2.

---

### T-05.05 · Repasses aos motoristas
> **Como** gestor da frota, **quero** registar o que pago aos meus motoristas **para** controlar os repasses.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `FLEET_MANAGER` | `/fleet/payments/pay` · Web (opcional, a frota ativa se quiser) | P3 | 🟡 | T-05.03, PA-05 |

**Origem:** US-18.01

**O que a tela faz**
- Lista os repasses por campanha e por mês.
- A frota define **um valor por mês por campanha**, igual para todos os motoristas dessa campanha.
- Permite marcar vários repasses como pagos de uma vez.

**Regras**
- O repasse é para motoristas com carro próprio e para independentes associados que entraram pela frota.
- O dinheiro passa **fora da plataforma**.
- Os meses pagos ficam bloqueados: mudar o valor depois não altera os meses já pagos.

---

# T-06 · Motorista (app)

### T-06.01 · Início do motorista
> **Como** motorista, **quero** ver a minha campanha atual, a instalação e os convites pendentes **para**
> comparecer e responder.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `FLEET_DRIVER`, `INDEPENDENT_DRIVER` | `/driver` · App | P1 | ⬜ | T-04.02 |

**Origem:** US-03.08, US-03.06, US-03.07 e US-08.03 (aceitar ou recusar os convites)

**O que a tela mostra**
- **Campanha atual:**
  - a campanha e a marca;
  - as datas;
  - o local e a hora da instalação e da remoção;
  - as regras de danos.
- **Valores:**
  - o motorista de frota **não vê** valores;
  - o motorista com carro próprio vê o valor que a frota lhe paga.
- **Convites pendentes**, para aceitar ou recusar sem consequências:
  - mudar de frota;
  - associação a uma frota;
  - campanha de uma frota.
- O estado da partilha de localização, com um atalho para T-06.02.

**Regras**
- O motorista de frota não aceita nem recusa campanhas: quem decide é o gestor.

**Critérios de aceitação**
1. Dado um motorista de frota sem carro próprio, então a API não devolve valores.
2. Dado um convite de transferência recusado, então nada muda e a frota nova não vê o contacto.

---

### T-06.02 · Partilha de localização (GPS)
> **Como** motorista, **quero** autorizar e acompanhar a partilha da localização **para** que os km sejam
> contados.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `FLEET_DRIVER`, `INDEPENDENT_DRIVER` | `/driver/tracking` · App | P1 | 🟡 | T-07.02, RNF-06 |

**Origem:** US-11.01, US-11.02 (envio pelo app), US-11.03 (+ PA-04)

**O que a tela faz**
- **Consentimento**, com um texto claro sobre:
  - para que serve;
  - quem vê: a posição com atraso e sem identificar o motorista;
  - por quanto tempo: só durante a campanha.
  - Regista a versão do texto, a data, a hora e o aparelho.
- **Enviar a localização** em lote, também em segundo plano. Sem internet, guarda e envia depois.
- **Estado:** a enviar, desligado ou sem pontos há 24 h. Mostra os km de hoje e da campanha.
- **Retirar o consentimento** a qualquer momento.

**Critérios de aceitação**
1. Dado o consentimento retirado, então o app deixa de enviar e o motorista, a frota e a Via Media são avisados.
2. Dado dois pontos que implicam 300 km/h, então o segundo é recusado pela API.
3. Dado um dia de pontos válidos, então os km ficam somados por matrícula e por concelho.

**❓ P8** A partilha é obrigatória? Os km afetam o pagamento? *Padrão:* é obrigatória; os km só contam para o
relatório e para a reputação.

---

### T-06.03 · Os meus dados (independente)
> **Como** motorista independente, **quero** manter os meus dados fiscais, o IBAN, o veículo e os documentos.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `INDEPENDENT_DRIVER` (o `FLEET_DRIVER` vê só os dados pessoais) | `/driver/profile` · App | P1 | 🟡 | T-00.03, T-05.02 |

**Origem:** US-02.06, US-05.01 (documentos do motorista e do veículo), US-04.01 (veículo do independente),
US-21.04 (ver a reputação)

**O que a tela faz**
- **Dados fiscais:** NIF e regime de IVA.
- **IBAN** com comprovativo. Um IBAN novo só vale depois de validado.
- **Veículo:** usa o mesmo formulário e as mesmas regras de T-05.02.
- **Documentos:** Cartão de Cidadão e certificado de matrícula, com o estado de cada um e reenvio dos recusados.
- **Reputação** da conta.

---

### T-06.04 · Os meus repasses
> **Como** motorista com carro próprio, **quero** ver o que a frota me pagou **para** conferir.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `FLEET_DRIVER` com carro próprio, independente associado | `/driver/payments` · App | P3 | ⬜ | T-05.05 |

**Origem:** US-18.02

**O que a tela faz**
- Lista os repasses por campanha e por mês, com o estado de cada um.
- Botão para reportar um problema (T-01.03).

---

### T-06.05 · Passar a independente
> **Como** motorista de frota, **quero** passar a independente **para** receber diretamente.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `FLEET_DRIVER` | `/driver/profile` (ação) · App | P3 | ⬜ | T-06.03 |

**Origem:** US-03.05

**O que a tela faz**
- Pede o NIF, o regime de IVA e o IBAN.
- Pede o carro: levar o carro próprio ou registar um novo.
- O pedido vai para validação em T-08.02.
- Se o carro estiver numa campanha, a mudança fica **agendada para o fim da campanha**.

**Critérios de aceitação**
1. Dado um carro em campanha, então a mudança só acontece depois do fim da campanha.

---

# T-07 · Instalador (app)

### T-07.01 · Trabalhos do instalador
> **Como** instalador, **quero** ver os carros a instalar e a remover por empresa e campanha **para** organizar
> o dia.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `INSTALLER` | `/installer`, `/installer/done` · App | P1 | ⬜ | T-02.06, PA-03 |

**Origem:** US-10.01, US-12.01 (lista de remoções)

**O que a tela faz**
- **Navegação:** empresa → campanha → matrícula.
- **Abas:** "Instalações" e "Remoções"; os trabalhos concluídos ficam à parte.
- **Cada carro** aparece 24 h antes, com:
  - a data, a hora e a morada;
  - os locais de aplicação e o tamanho;
  - as regras.
- Botão **"O carro não compareceu"** no topo de cada carro.

**Regras**
- O instalador **não vê** valores, nem o nome ou o contacto do motorista.
- Só vê as agências que o registaram.

**Critérios de aceitação**
1. Dado um instalador ligado às agências A e B, então cada empresa mostra só as campanhas dela.
2. A resposta da API não contém valores nem dados do motorista.

---

### T-07.02 · Instalação de um carro
> **Como** instalador, **quero** fotografar, conferir, registar danos e confirmar a instalação **para** dar
> baixa no carro.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `INSTALLER` | `/installer/jobs/:id` · App | P1 | 🟡 | T-07.01, RNF-07 |

**Origem:** US-10.02, US-10.03, US-10.04, US-10.05 (+ PA-01)

**Passos**
1. **Fotos antes** de cada área onde vai o vinil.
   - Ângulos: frente, traseira, lateral esquerda, lateral direita e detalhe.
   - Só pela câmara, com prova de captura (RNF-07).
2. **Conferir as regras** da campanha, com "Selecionar tudo".
3. **Danos:** cada dano tem uma descrição e uma foto própria. Só a agência vê os danos.
   - Política "não aplicar": o carro passa a `REJECTED_DAMAGE` e não é instalado.
   - Política "o instalador avalia": pode aplicar, com o dano registado.
4. **Fotos depois** de cada local. O carro passa a `INSTALLED`.
5. **Não compareceu:** o carro passa a `NO_SHOW` e a vaga deixa de contar.
   - A reputação da conta desce e o caso vai para T-08.12.

**Back-end**
- A baixa do **último** carro, seja instalado, recusado por dano ou sem comparência, faz o seguinte:
  - passa a campanha a `ACTIVE`;
  - avisa a agência, a marca e os participantes;
  - inicia as prestações (PA-05) e a cobrança do plano (PA-06).

**Critérios de aceitação**
1. Dado uma foto da galeria, então o app não a aceita.
2. Dado uma foto a 5 km do local, então é aceite mas marcada para revisão.
3. Dado a política "não aplicar" e um dano, então o carro fica `REJECTED_DAMAGE`.
4. Dado 30 carros, quando o último recebe baixa, então a campanha fica `ACTIVE`.
5. Dado cada instalação, então a agência e a marca recebem "instalação concluída".

**❓ P7** Quem tira as fotos antes? *Padrão:* o instalador, no local.

---

### T-07.03 · Remoção de um carro
> **Como** instalador, **quero** confirmar a remoção com fotos **para** provar o estado do carro.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `INSTALLER` | `/installer/jobs/:id` (tipo remoção) · App | P1 | ⬜ | T-07.02, PA-01 |

**Origem:** US-12.02

**O que a tela faz**
- Pede as fotos antes e depois da remoção, com prova de captura.
- Permite registar, com foto, os danos encontrados na remoção.
- No fim, o carro passa a `REMOVED`.

**Regras**
- Sem remoção na plataforma, os carros passam a `COMPLETED` no fim do prazo de reclamação (PA-05).

---

# T-08 · Backoffice Via Media

### T-08.01 · Painel da Via Media
> **Como** Administração Via Media, **quero** ver os números do negócio **para** acompanhar a operação.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Equipa Via Media | `/admin` · Web | P2 | ⬜ | Vários |

**Origem:** US-20.01

**O que a tela mostra**
- **Pendentes:** contas a validar e documentos pendentes.
- **Operação:** campanhas ativas e carros na rua.
- **Dinheiro:** recebido, em atraso, a pagar e pago.
- Problemas abertos.
- Gráfico dos últimos 6 meses, funil de cadastros e atividade recente.

---

### T-08.02 · Validar contas
> **Como** Operações Via Media, **quero** aprovar ou recusar contas novas, alterações de IBAN e pedidos de
> motoristas **para** que só operem empresas e pessoas reais.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `PLATFORM_ADMIN`, `PLATFORM_OPS` | `/admin/accounts` · Web | P1 | ⬜ | T-00.02, T-00.03 |

**Origem:** US-02.05, US-02.06 (validação), US-06.01 (validar marcas), US-03.05 (validar a passagem a independente)

**O que a tela faz**
- **Abas:**
  - "Contas novas" (inclui marcas registadas pelas agências);
  - "Alterações de IBAN";
  - "Pedidos de motoristas".
- **Cada pedido** mostra os dados, o responsável, os documentos e os veículos.
- **Decisão:** `APPROVED` ou `REJECTED`, com nota obrigatória na recusa.
- O responsável é avisado por e-mail e no app.

**Regras**
- Uma conta recusada pode corrigir e reenviar (T-00.05).
- Uma conta não validada não entra no inventário nem recebe campanhas.

**Critérios de aceitação**
1. Dado uma conta aprovada, então o responsável é avisado e passa a operar.
2. Dado uma recusa sem nota, então é recusada.
3. Dado um IBAN validado, então os pagamentos seguintes usam o IBAN novo.

---

### T-08.03 · Utilizadores e contas
> **Como** Administração Via Media, **quero** gerir pessoas e contas **para** administrar os acessos.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `PLATFORM_ADMIN` (gere), `PLATFORM_OPS` (consulta) | `/admin/users`, `/admin/users/:orgId` · Web | P1 | ✅ pessoas · ⬜ contas | T-00.01 |

**Origem:** US-20.02, US-02.03, US-21.02

**O que a tela faz**
- **Lista** com filtros por conta, estado, nível de acesso e nome ou e-mail, com paginação. Usa
  `/api/v1/admin/users` (✅).
- **Ações sobre pessoas:**
  - criar uma pessoa com link de ativação;
  - suspender ou bloquear, com motivo;
  - reativar;
  - repor o segundo fator;
  - reenviar o e-mail de ativação.
- **Criar conta por convite (P2):** indicar o tipo, o nome, o NIF, o e-mail e o responsável. A conta nasce
  `APPROVED`.
- **Suspender ou bloquear a conta inteira** (a empresa):
  - as sessões terminam na hora;
  - a Via Media decide se os carros em campanha ficam até ao fim ou saem.
- **Detalhe da conta:** pessoas, veículos, campanhas e documentos.

**Regras**
- Ninguém altera o estado da própria conta.
- A Operações só consulta.

**Critérios de aceitação**
1. Dado uma suspensão ou um bloqueio, então todas as sessões da pessoa ou da conta terminam na hora.
2. Dado um utilizador da Operações, então não vê os botões de alteração e a API recusa.

---

### T-08.04 · Equipa e cargos
> **Como** Administração Via Media, **quero** gerir a equipa e as permissões por área.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `PLATFORM_ADMIN` | `/admin/team` · Web | P3 | 🟡 | T-08.03 |

**Origem:** US-20.03

**O que a tela faz**
- Cada área do backoffice tem 3 níveis de acesso: sem acesso, consultar ou gerir.
- **Cargos de base** (ajustáveis, mas não apagáveis):
  - Administração;
  - Operações;
  - Financeiro.
- Permite criar cargos novos e ajustar as permissões de uma pessoa só.

---

### T-08.05 · Documentos (revisão manual)
> **Como** Operações Via Media, **quero** uma fila de documentos para aprovar ou recusar **para** validar as
> contas e os carros.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `PLATFORM_ADMIN`, `PLATFORM_OPS` | `/admin/documents` · Web | P1 | 🟡 | T-01.05, T-05.02, RNF-08 |

**Origem:** US-05.03, US-05.02 (mostrar a pontuação da verificação automática) (+ PA-10)

**O que a tela faz**
- **Fila** ordenada pelos documentos mais antigos.
- Mostra o documento ao lado dos dados declarados.
- **Decisão:** aprovar ou recusar, com motivo obrigatório na recusa.
- Pode decidir antes de a verificação automática acabar.

**Critérios de aceitação**
1. Dado a aprovação do último documento de um carro, então o carro passa a `ACTIVE`.
2. Dado uma recusa, então o dono é avisado com o motivo.

---

### T-08.06 · Veículos e modelos
> **Como** Operações e Administração Via Media, **quero** consultar todos os carros e manter a lista de modelos
> **para** dar suporte e manter as categorias certas.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `PLATFORM_ADMIN`, `PLATFORM_OPS` | `/admin/vehicles` · Web | P2 | 🟡 | T-05.02 |

**Origem:** US-20.04 (carros), US-04.03 (catálogo), US-04.04 (decidir os pedidos), US-04.05 (+ PA-11)

**O que a tela faz**
- **Carros:** conta, motorista, documentos e campanha atual.
- **Catálogo de modelos:** marca, modelo, anos e categorias.
- **Pedidos de inclusão de modelo:** incluir com as categorias, ou recusar com motivo. O pedinte é avisado.
- **Atualizar a lista da Uber (P3):**
  - envia o CSV novo;
  - mostra o que entra, o que sai e o que muda, antes de aplicar.
  - Os carros que perdem uma categoria não saem das campanhas em curso.

---

### T-08.07 · Campanhas (consulta)
> **Como** Operações Via Media, **quero** consultar todas as campanhas **para** dar suporte.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Equipa Via Media | `/admin/campaigns`, `/admin/operation` · Web | P2 | ⬜ | T-02.03 |

**Origem:** US-20.04 (campanhas)

**O que a tela faz**
- Lista todas as campanhas, com os valores, o estado, as vagas e os problemas.
- Mostra os carros em campanha, com filtros por motorista, local e estado.

---

### T-08.08 · Pagamentos a receber (das agências)
> **Como** Financeiro Via Media, **quero** acompanhar o que as agências me devem **para** receber o valor dos
> participantes e o plano.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `PLATFORM_ADMIN`, `PLATFORM_FINANCE` | `/admin/payments/receive` · Web | P1 | 🟡 | T-02.10, PA-06 |

**Origem:** US-16.02, US-16.03 (+ PA-06)

**O que a tela faz**
- Lista, por agência e campanha:
  - as prestações do valor dos participantes;
  - as faturas do plano.
- Mostra o estado de cada uma e o comprovativo de baixa enviado pela agência.
- Se o dinheiro não entrou, permite **reportar um problema** (T-01.03).

**Critérios de aceitação**
1. Dado uma campanha `ACTIVE`, então as faturas do plano aparecem nas datas das prestações, com o preço
   congelado × os carros ativos.

**❓ P10** Preço dos planos. *Padrão:* €3 / €5 / €8 por carro por mês.

---

### T-08.09 · Pagamentos a pagar (recibos e lote SEPA)
> **Como** Financeiro Via Media, **quero** conferir os recibos e pagar os participantes em lote **para** pagar
> só o que está certo e já foi recebido.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `PLATFORM_ADMIN`, `PLATFORM_FINANCE` | `/admin/payments/pay` · Web | P1 | 🟡 | T-04.04, T-08.08 |

**Origem:** US-15.03, US-15.04, US-15.05

**O que a tela faz**
- **Conferir o recibo:**
  - NIF do emissor e NIF de quem paga;
  - valor e IVA conforme o regime;
  - fotos atuais.
- **Recusar:** motivo obrigatório. Abre logo uma conversa em Problemas (T-01.03).
- **Aprovar:** o pagamento fica disponível em até 5 dias úteis.
- **Pronto a pagar:** só depois de a agência pagar essa prestação.
- **Lote SEPA:**
  - selecionar os pagamentos prontos e gerar o **SEPA XML** (`pain.001.001.03`) e o CSV;
  - gerar o lote já conta como pago;
  - anexar o comprovativo do banco.
- **Pagamento avulso:** marcar um ou vários como pagos, com comprovativo.
- O participante é avisado em cada passo.

**Critérios de aceitação**
1. Dado uma prestação aprovada sem o pagamento da agência, então não aparece como "pronta a pagar".
2. Dado 3 pagamentos selecionados, então o XML tem 3 transferências com os IBAN validados.
3. Dado uma recusa, então o participante recebe o motivo e consegue reenviar no mesmo pedido.

**❓ P1 ⚖️ / P9** É preciso licença do Banco de Portugal? *Padrão:* o pacote "com pagamentos" espera pelo
parecer; o pacote "só plataforma" funciona já.

---

### T-08.10 · Recibos e comprovativos
> **Como** Financeiro Via Media, **quero** ver todos os recibos e comprovativos num só lugar **para** conferir a
> contabilidade.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `PLATFORM_ADMIN`, `PLATFORM_FINANCE` | `/admin/payments/receipts`, `/admin/payments/proofs` · Web | P2 | ⬜ | T-08.09 |

**Origem:** US-15.06

**O que a tela faz**
- Mostra os comprovativos por fluxo:
  - marca → agência;
  - agência → Via Media;
  - lote da Via Media;
  - pagamentos avulsos da Via Media;
  - agência → participante.
- Exporta os recibos por campanha em ZIP e os lotes em XML e CSV.

---

### T-08.11 · Planos e preços
> **Como** Administração Via Media, **quero** gerir os planos, as regras da sugestão de preço e o plano de cada
> agência.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| `PLATFORM_ADMIN`, `PLATFORM_FINANCE` | `/admin/plans` · Web | P1 | 🟡 | T-08.03 |

**Origem:** US-17.01, US-17.02, US-07.02 (configurar os fatores de preço)

**O que a tela faz**
- **Planos:** criar, editar e arquivar. Cada plano tem:
  - um nome e um preço por carro ativo por mês, sem IVA;
  - as funções incluídas.
- **Funções que um plano pode incluir:**
  - Campanhas;
  - Km;
  - Categorias;
  - No-show;
  - Pagamentos em lote;
  - Pagamentos pela Via Media;
  - Instaladores;
  - Licenças municipais.
- **Planos iniciais:**
  - Básico: €3;
  - Profissional: €5;
  - Completo: €8.
- **Mudar o plano de uma agência (P2):** vale para as campanhas publicadas a partir daí.
- **Fatores da sugestão de preço:** bases por categoria, fatores por cidade, por local e por tamanho, e
  descontos.

**Regras**
- Um plano arquivado não é oferecido a novas agências; quem já o tem continua com ele.

**Critérios de aceitação**
1. Dado uma mudança de plano, então as campanhas já publicadas mantêm o preço congelado.

---

### T-08.12 · Casos: desistências, incidentes, alertas e problemas
> **Como** Operações e Financeiro Via Media, **quero** uma fila única dos casos a decidir **para** resolver e
> penalizar com justiça.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Equipa Via Media (cada aba conforme o cargo) | `/admin/problems` · Web | P2 | 🟡 | T-04.03, T-01.03 |

**Origem:** US-08.04 e US-11.05 (analisar as desistências), US-10.05 (no-shows), US-11.04 (resolver os
incidentes), US-21.01, US-21.03 (decidir os recursos), US-15.07 (problemas escalados) (+ PA-09)

**O que a tela faz**
- **Abas:**
  - Desistências e no-shows;
  - Incidentes;
  - Alertas e bloqueios;
  - Pagamentos (só para o Financeiro).
- **Desistência:** aceitar, enviar um alerta, suspender ou bloquear (T-08.03).
- **Incidente:** o carro volta a `ACTIVE` ou passa a `REMOVED`.
- **Enviar alerta:**
  - motivo, mensagem e prazo para corrigir;
  - um alerta novo substitui o anterior;
  - modelos de texto editáveis com `{nome}`, `{conta}`, `{motivo}` e `{prazo}`.
- **Recurso:** aceitar (o alerta sai ou a conta é desbloqueada) ou recusar com uma resposta.
- **Problema de pagamento escalado:** entrar na conversa e decidir, com uma nota de resolução.

**Critérios de aceitação**
1. Dado um incidente resolvido, então o estado do carro muda e a agência vê a mudança no painel.
2. Dado um alerta enviado, então a pessoa vê-o em T-01.04 e fica registado quando o abriu.

**❓ P11** Que faltas levam a uma penalidade? *Padrão:* é sempre uma pessoa da Via Media que decide, sem multa.

---

### T-08.13 · Auditoria
> **Como** Administração Via Media, **quero** consultar quem alterou o quê e quando **para** investigar
> problemas.

| Quem usa | Rota / canal | Prioridade | Back-end | Depende de |
|---|---|---|---|---|
| Equipa Via Media | `/admin/audit` · Web | P2 | 🟡 | RNF-11 |

**Origem:** US-20.05

**O que a tela faz**
- **Pesquisa** por tabela, registo, pessoa, pedido e período.
- Mostra o **antes e o depois** de cada alteração.

**Regras**
- O histórico não pode ser alterado nem apagado.
- O registo automático já está feito; falta a consulta e a tela.

---

## Correspondência: história de origem → tela

| Origem | Tela / item |
|---|---|
| US-01.01 | T-00.01, RNF-03 |
| US-01.02 | T-00.01 |
| US-01.03 | T-00.01, T-01.01 |
| US-01.04, US-01.05, US-01.06 | T-01.01 |
| US-01.07 | T-00.05, RNF-03 |
| US-02.01 | T-00.02 |
| US-02.02 | T-00.03 |
| US-02.03 | T-00.04, T-08.03 |
| US-02.04 | T-01.06, T-00.04 |
| US-02.05 | T-08.02, T-00.05 |
| US-02.06 | T-01.05, T-06.03, T-05.03, T-08.02 |
| US-03.01, US-03.02, US-03.04, US-03.06, US-03.07 | T-05.03 (aceites em T-06.01; registo em T-00.04) |
| US-03.03 | T-05.02 |
| US-03.05 | T-06.05, T-08.02 |
| US-03.08 | T-06.01 |
| US-04.01, US-04.03, US-04.04 | T-05.02 (independente em T-06.03; catálogo em T-08.06) |
| US-04.02 | T-05.04 |
| US-04.05 | T-08.06, PA-11 |
| US-05.01 | T-01.05, T-05.02, T-06.03, T-00.03 |
| US-05.02 | PA-10, T-08.05 |
| US-05.03 | T-08.05 |
| US-06.01 | T-02.05, T-08.02 |
| US-06.02 | T-02.06 |
| US-06.03, US-06.04 | T-02.12 |
| US-07.01, US-07.02, US-07.03, US-07.05 | T-02.02 (fatores de preço em T-08.11) |
| US-07.04 | PA-02, T-04.01 |
| US-07.06 | T-02.03 |
| US-07.07 | PA-01, RNF-10 |
| US-08.01 | T-04.01 |
| US-08.02, US-08.03 | T-04.02 (aceite do associado em T-06.01) |
| US-08.04 | T-04.03, T-08.12 |
| US-08.05 | T-02.03 |
| US-09.01, US-09.02, US-09.03 | PA-03, T-04.03, T-04.01 |
| US-10.01 | T-07.01 |
| US-10.02, US-10.03, US-10.04, US-10.05 | T-07.02, RNF-07 |
| US-10.06 | T-02.06 |
| US-11.01, US-11.02, US-11.03 | T-06.02, PA-04 |
| US-11.04, US-11.05 | T-04.03, T-08.12 |
| US-12.01 | PA-01, T-07.01 |
| US-12.02 | T-07.03 |
| US-12.03 | T-04.03, PA-05 |
| US-12.04 | T-02.04 |
| US-13.01, US-13.02, US-13.03 | T-03.01, T-03.02 |
| US-13.04 | PA-07 |
| US-14.01 | T-02.08 |
| US-14.02 | T-02.03 |
| US-14.03 | T-02.07 |
| US-15.01 | PA-05, T-04.04 |
| US-15.02 | T-04.04 |
| US-15.03, US-15.04, US-15.05 | T-08.09 (pacote "só plataforma" em T-02.10) |
| US-15.06 | T-08.10, T-02.10, T-04.04 |
| US-15.07 | T-01.03, T-08.12 |
| US-16.01 | T-02.09, T-03.03, PA-08 |
| US-16.02 | T-02.10, T-08.08, PA-05 |
| US-16.03 | T-02.10, T-08.08, PA-06 |
| US-17.01, US-17.02 | T-08.11 |
| US-17.03 | T-02.11 |
| US-18.01 | T-05.05 |
| US-18.02 | T-06.04 |
| US-19.01 | T-01.02, RNF-09 |
| US-19.02 | PA-07, RNF-09 |
| US-19.03 | T-01.01 |
| US-20.01 | T-08.01 |
| US-20.02 | T-08.03 |
| US-20.03 | T-08.04 |
| US-20.04 | T-08.06, T-08.07 |
| US-20.05 | T-08.13 |
| US-21.01, US-21.03 | T-08.12, T-01.04 |
| US-21.02 | T-08.03, T-00.05 |
| US-21.04 | PA-09, T-05.01, T-06.03 |
| US-22.01 | T-00.02, T-00.03, T-00.05 |
| US-22.02, US-22.03 | T-01.01 |
| US-22.04 | PA-12 |

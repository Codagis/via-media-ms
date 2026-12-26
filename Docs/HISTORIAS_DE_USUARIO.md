# Via Media — Histórias de Usuário

> Todas as histórias de usuário do sistema, de ponta a ponta: do cadastro ao pagamento final.
> Fontes: `Fluxo_App.docx` (pedido do cliente), `Requisitos_Via_Media.md`, protótipo e backend já iniciado.
>
> **Como ler cada história**
> - **História:** quem quer o quê, e para quê.
> - **Prioridade:** ordem de desenvolvimento. **P1** = base sem a qual nada funciona; **P2** = fluxo
>   principal; **P3** = complementos.
> - **Estado:** ✅ já feito no backend · 🟡 parcialmente feito · ⬜ por fazer.
> - **Requisitos:** regras de negócio e dados.
> - **Critérios de aceitação:** como verificar que está pronta (formato *Dado / Quando / Então*).
> - **❓ Pergunta ao dono:** quando a história depende de uma decisão. Remete para o número da pergunta em
>   [`PERGUNTAS_DONO_DO_SISTEMA.md`](PERGUNTAS_DONO_DO_SISTEMA.md) e indica o **padrão**: o que será feito
>   se não houver resposta.

---

## Glossário de siglas e termos

| Sigla / termo | Significado |
|---|---|
| **TVDE** | Transporte em Veículo Descaracterizado a partir de plataforma Eletrónica: carros de motoristas de aplicativo (Uber, Bolt) |
| **NIF** | Número de Identificação Fiscal: o "CPF/CNPJ" português, 9 algarismos. Para empresas também se chama NIPC |
| **IBAN** | International Bank Account Number: número da conta bancária, em Portugal com 25 caracteres (`PT50 …`) |
| **IVA** | Imposto sobre o Valor Acrescentado: imposto sobre o consumo, 23% no continente, 22% na Madeira, 16% nos Açores |
| **IRS** | Imposto sobre o Rendimento das Pessoas Singulares: imposto de renda de pessoa física em Portugal |
| **Recibo verde** | Documento fiscal do trabalhador autónomo, emitido no Portal das Finanças |
| **Fatura-recibo** | Nota fiscal de empresa que também comprova o recebimento (usada pelas frotas) |
| **Regime de isenção de IVA** | Autónomo com faturação baixa que, por lei (art. 53.º do CIVA, o Código do IVA), não cobra IVA |
| **SEPA** | Single Euro Payments Area: sistema europeu de transferências em euro. O **SEPA XML** (formato `pain.001`) é um arquivo com várias transferências para importar no banco de uma vez |
| **CSV** | Arquivo de planilha em texto (colunas separadas por `;`), abre no Excel |
| **PDF** | Arquivo de documento para impressão |
| **GPS** | Localização por satélite do telemóvel (celular) |
| **RGPD** | Regulamento Geral sobre a Proteção de Dados: a "LGPD" europeia |
| **MFA / segundo fator** | Segundo passo no login além da senha: código de 6 dígitos de um aplicativo autenticador |
| **TOTP** | Time-based One-Time Password: o código de 6 dígitos que muda a cada 30 segundos no aplicativo autenticador (Google Authenticator, Microsoft Authenticator) |
| **Keycloak** | Sistema que faz o login, guarda as senhas e o segundo fator |
| **Snapshot do contrato** | Cópia congelada dos termos da campanha no momento da publicação, com uma impressão digital (hash SHA-256) que prova que não foi alterada |
| **Hash** | "Impressão digital" de um arquivo ou texto: qualquer alteração muda o hash |
| **Prova de captura** | Pacote da fotografia: imagem, hash, hora, GPS e assinatura do aparelho, que prova que a foto foi tirada naquele momento pela câmera do app |
| **No-show** | Carro confirmado que não apareceu na instalação |
| **Matrícula** | Placa do carro, formato `XX-XX-XX` |
| **Distrito / Concelho** | Divisões de Portugal, equivalentes a estado / município |
| **Prestação** | Cada pagamento do plano de pagamento da campanha (único ou mensal) |
| **Repasse** | Valor que a frota paga ao seu motorista |
| **Marca branca** | Logótipo e cores da agência na área dela e na das marcas clientes |
| **Via Media** | A dona da plataforma. "Equipa Via Media" = administração, operações e financeiro |

## Atores

| Ator | Papel no sistema | Canal |
|---|---|---|
| Administração Via Media | `PLATFORM_ADMIN` | Web |
| Operações Via Media | `PLATFORM_OPS` | Web |
| Financeiro Via Media | `PLATFORM_FINANCE` | Web |
| Administrador da agência | `AGENCY_ADMIN` | Web |
| Utilizador da agência | `AGENCY_USER` | Web |
| Utilizador da marca (anunciante) | `ADVERTISER_USER` | Web |
| Gestor da frota | `FLEET_MANAGER` | Web e app |
| Motorista de frota | `FLEET_DRIVER` | App |
| Motorista independente | `INDEPENDENT_DRIVER` | App |
| Instalador | `INSTALLER` | App |
| Sistema | Tarefas automáticas agendadas | — |

## Regras transversais (valem para todas as histórias)

- **Mensagens** ao usuário em português de Portugal.
- **Erros** da API sempre com código estável (ex.: `mfa_required`, `account_blocked`), sem detalhes internos.
- **Auditoria:** toda criação, alteração e remoção fica registada automaticamente com quem, quando e o
  pedido (✅ já feito).
- **Privacidade entre partes:** a agência **nunca** vê nome nem contacto do motorista; a marca **não vê**
  frotas, motoristas nem valores dos participantes. Exceção (decidida a 24/12/2026, T-02.10): nas campanhas pagas pela
  agência (pacote "só plataforma"), a agência vê o nome e o IBAN de quem recebe (frota ou independente) e o recibo que
  lhe foi emitido, porque é ela que paga; nunca os contactos nem o nome dos motoristas de uma frota.
- **Dinheiro:** valores em euro, sem IVA salvo indicação; operações de dinheiro e reservas aceitam o
  cabeçalho `Idempotency-Key` (repetir o mesmo pedido não duplica a operação).
- **Estados:** toda mudança de estado segue as transições permitidas; transições inválidas são recusadas.

## Índice dos épicos

| Épico | Tema |
|---|---|
| [E01](#e01--acesso-e-segurança) | Acesso e segurança |
| [E02](#e02--cadastro-e-validação-de-contas) | Cadastro e validação de contas |
| [E03](#e03--frota-e-motoristas) | Frota e motoristas |
| [E04](#e04--veículos-e-categorias) | Veículos e categorias |
| [E05](#e05--documentos-e-antifraude) | Documentos e antifraude |
| [E06](#e06--agência-clientes-instaladores-e-configurações) | Agência: clientes, instaladores e configurações |
| [E07](#e07--campanhas) | Campanhas |
| [E08](#e08--participação-aceite-e-reserva) | Participação, aceite e reserva |
| [E09](#e09--confirmações-substitutos-e-fecho-das-inscrições) | Confirmações, substitutos e fecho das inscrições |
| [E10](#e10--instalação) | Instalação |
| [E11](#e11--execução-da-campanha) | Execução da campanha |
| [E12](#e12--remoção-encerramento-e-relatório) | Remoção, encerramento e relatório |
| [E13](#e13--área-do-anunciante-marca) | Área do anunciante (marca) |
| [E14](#e14--painel-da-agência) | Painel da agência |
| [E15](#e15--pagamentos-aos-participantes) | Pagamentos aos participantes |
| [E16](#e16--pagamentos-entre-empresas-e-cobrança-do-plano) | Pagamentos entre empresas e cobrança do plano |
| [E17](#e17--planos) | Planos |
| [E18](#e18--repasses-da-frota) | Repasses da frota |
| [E19](#e19--notificações) | Notificações |
| [E20](#e20--backoffice-da-via-media) | Backoffice da Via Media |
| [E21](#e21--alertas-bloqueios-recursos-e-reputação) | Alertas, bloqueios, recursos e reputação |
| [E22](#e22--privacidade-e-dados-pessoais) | Privacidade e dados pessoais |

---

## E01 — Acesso e segurança

### US-01.01 · Entrar na plataforma
> **Como** qualquer usuário, **quero** entrar com e-mail e senha **para** usar a minha área.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ✅ Feito (Keycloak + API) | — |

**Requisitos**
- Login pelo Keycloak (sistema de login), com e-mail e senha.
- A API aceita apenas tokens emitidos pelo Keycloak para a Via Media e verifica, a cada pedido, se a pessoa
  existe e o estado da conta na base de dados (é a fonte de verdade dos papéis e do estado).
- Senha: mínimo 12 caracteres, com maiúscula, minúscula, número e símbolo; não pode conter o e-mail nem
  repetir as últimas 5.
- 5 tentativas erradas: espera progressiva de 1 a 15 minutos.
- Sessão: expira após 30 minutos sem uso ou 10 horas no total.

**Critérios de aceitação**
1. Dado um usuário ativo, quando entra com e-mail e senha corretos, então acede à sua área.
2. Dado 5 tentativas erradas, quando tenta de novo, então é obrigado a esperar.
3. Dado um token inválido, expirado ou de outro sistema, quando chama a API, então recebe `401 invalid_token`.
4. Dado uma identidade sem pessoa na Via Media, então recebe `401 account_not_provisioned`.

### US-01.02 · Recuperar a senha
> **Como** usuário, **quero** redefinir a senha por e-mail **para** voltar a entrar se a esquecer.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ✅ Feito (Keycloak) | US-01.01 |

**Requisitos**
- Link "Esqueci a senha" no login; o e-mail traz um link com validade.
- A resposta é igual com e sem conta (não revela que e-mails existem).

**Critérios de aceitação**
1. Dado um e-mail registado, quando pede a recuperação, então recebe o link e consegue definir nova senha.
2. Dado um e-mail não registado, então vê a mesma mensagem de sucesso e nenhum e-mail é enviado.

### US-01.03 · Ativar ou desativar o segundo fator
> **Como** usuário, **quero** ligar ou desligar o segundo fator (código de 6 dígitos de um aplicativo
> autenticador) **para** proteger a minha conta.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ✅ Feito | US-01.01 |

**Requisitos**
- `GET/PUT /api/v1/me/security/mfa`.
- **Ligar:** no próximo login o Keycloak pede para configurar o aplicativo autenticador (lendo um QR code)
  e, depois, pede o código em todos os logins.
- **Desligar:** exige ter entrado com o código há menos de 5 minutos (confirmação recente); apaga o
  autenticador e termina todas as sessões.
- **Equipa Via Media:** segundo fator sempre obrigatório, não pode ser desligado.
- Sem o código no login atual, quem tem segundo fator só acede ao próprio perfil e às definições de
  segurança (`403 mfa_required`); o app deve pedir novo login.

**Critérios de aceitação**
1. Dado um usuário sem segundo fator, quando liga, então no próximo login configura o autenticador.
2. Dado um usuário com segundo fator, quando tenta desligar sem login recente com código, então recebe
   `401 step_up_required`.
3. Dado um membro da equipa Via Media, quando tenta desligar, então recebe `422`.

### US-01.04 · Terminar todas as sessões
> **Como** usuário, **quero** terminar as sessões abertas noutros aparelhos **para** cortar acessos que não
> reconheço.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ✅ Feito | US-01.01 |

**Critérios de aceitação**
1. Quando chamo `POST /api/v1/me/security/sessions/revoke`, então todas as sessões terminam e os outros
   aparelhos precisam de novo login.

### US-01.05 · Ver o meu perfil
> **Como** usuário, **quero** ver os meus dados, a minha conta e os meus níveis de acesso **para** saber o
> que posso fazer.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ✅ Feito (`GET /api/v1/me`) | US-01.01 |

### US-01.06 · Editar os meus dados de contacto
> **Como** usuário, **quero** alterar nome e telefone **para** manter os dados atualizados.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-01.05 |

**Requisitos**
- Campos: nome (até 150), telefone (indicativo + 9 a 12 algarismos). O e-mail muda pelo Keycloak, com
  confirmação no novo endereço.
- NIF e IBAN **não** mudam por aqui (ver US-02.06).

**Critérios de aceitação**
1. Dado um telefone inválido, quando grava, então recebe `400` com o campo indicado.
2. Dado dados válidos, quando grava, então a alteração fica auditada.

### US-01.07 · Acesso limitado de conta bloqueada ou suspensa
> **Como** Via Media, **quero** que contas suspensas não entrem e contas bloqueadas só consultem **para**
> aplicar as penalidades.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ✅ Feito | US-01.01 |

**Critérios de aceitação**
1. Dado uma conta **suspensa**, quando chama a API, então recebe `401 account_suspended`.
2. Dado uma conta **bloqueada**, quando faz uma leitura, então funciona; quando tenta alterar algo fora do
   próprio perfil, então recebe `403 account_blocked`.
3. Dado uma suspensão ou bloqueio, então todas as sessões da pessoa terminam na hora.

---

## E02 — Cadastro e validação de contas

### US-02.01 · Cadastro público de empresa (agência, marca direta, frota)
> **Como** empresa, **quero** criar a minha conta sozinha **para** começar a usar a plataforma.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-01.01 |

**Requisitos**
- Dados: tipo (agência, marca com contrato direto, frota), nome, NIF da empresa (com dígito de controlo),
  e-mail, morada, código postal (`0000-000`), distrito, concelho, responsável (nome, e-mail, telefone).
- Agência e marca direta escolhem o **plano** (E17).
- Cria a organização em `PENDING` (pendente) e o primeiro usuário (administrador) no Keycloak; o e-mail de
  ativação pede para confirmar o e-mail e definir a senha.
- NIF e e-mail únicos na plataforma.
- Conta pendente pode completar dados e enviar documentos, mas **não** participa nem cria campanhas.

**Critérios de aceitação**
1. Dado um NIF inválido ou já registado, então o cadastro é recusado com a mensagem do campo.
2. Dado um cadastro válido, então a conta fica `PENDING` e aparece em "Validar contas" (US-02.05).
3. Dado uma conta pendente, quando tenta publicar uma campanha ou reservar vagas, então é recusado.

**Notificações:** e-mail de ativação ao responsável; aviso à Operações Via Media de conta nova.

### US-02.02 · Cadastro público de motorista independente
> **Como** motorista dono do próprio carro, **quero** registar-me no app **para** receber campanhas.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-02.01 |

**Requisitos**
- Dados: nome, e-mail, telefone, NIF (pessoa: começa por 1, 2 ou 3), **regime de IVA** (isento ou normal),
  IBAN com comprovativo bancário, e o **primeiro veículo** (US-04.01).
- Cria organização `INDEPENDENT` em `PENDING` com o próprio motorista.

**Critérios de aceitação**
1. Dado o cadastro concluído, então a conta, o IBAN e o veículo ficam pendentes de validação.
2. Dado um NIF de empresa, então é recusado.

**✅ Resposta do dono — P3 (Quem pode participar), 10/12/2026:** o sistema não distingue carros TVDE de carros
particulares: qualquer carro serve.

**❓ Pergunta ao dono — P1 (Legalidade) ⚖️:** um carro TVDE pode andar com publicidade na carroçaria sem
autorização do IMT (Instituto da Mobilidade e dos Transportes) ou da plataforma (Uber, Bolt)? *Padrão:*
avançar com TVDE e confirmar com um jurista antes do lançamento.

### US-02.03 · Conta criada por convite da Via Media
> **Como** Administração Via Media, **quero** criar contas já aprovadas para empresas fechadas pelo
> comercial **para** acelerar a entrada delas.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | 🟡 Criação de pessoas feita; falta a criação da organização com convite | US-02.01 |

**Requisitos**
- A Via Media indica tipo, nome, NIF, e-mail e responsável; a conta nasce `APPROVED` (aprovada).
- O responsável recebe o link de ativação (confirmar e-mail e definir a senha).
- IBAN e documentos continuam a passar pela validação.

**Critérios de aceitação**
1. Dado o convite enviado, quando o responsável ativa, então entra já com a conta aprovada.
2. Dado um IBAN enviado depois, então ele só vale após validação (US-02.06).

### US-02.04 · Gestão de pessoas da minha empresa
> **Como** administrador da agência ou gestor da frota, **quero** convidar e gerir as pessoas da minha
> empresa **para** dividir o trabalho.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-02.01 |

**Requisitos**
- Agência: convida `AGENCY_ADMIN` ou `AGENCY_USER`. Frota: convida outros gestores.
- Pode desativar uma pessoa da própria empresa; não pode desativar a si próprio nem o último administrador.
- O `AGENCY_USER` opera campanhas mas **não** mexe em plano, IBAN, pagamentos nem marca branca.

**Critérios de aceitação**
1. Dado um convite, então a pessoa recebe o link e entra ligada à mesma empresa.
2. Dado o último administrador, quando tentam desativá-lo, então é recusado.

### US-02.05 · Validar contas novas
> **Como** Operações Via Media, **quero** analisar e aprovar ou recusar as contas novas **para** garantir
> que só empresas e motoristas reais operam.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-02.01, US-02.02 |

**Requisitos**
- Lista "Validar contas" com dados, responsável, documentos e veículos de cada conta pendente.
- Decisão: `APPROVED` ou `REJECTED` com nota obrigatória na recusa.
- Conta recusada pode corrigir os dados e reenviar para nova análise.
- Conta não validada não entra no inventário nem recebe campanhas.

**Critérios de aceitação**
1. Dado uma conta aprovada, então o responsável é avisado e passa a operar.
2. Dado uma recusa sem nota, então é recusada.
3. Dado uma recusa, então o responsável vê o motivo e pode corrigir.

**Notificações:** e-mail e app ao responsável com o resultado.

### US-02.06 · Alterar e validar o IBAN
> **Como** quem recebe pagamentos, **quero** registar ou mudar o IBAN com comprovativo bancário **para**
> receber na conta certa, e **como** Via Media **quero** validá-lo antes de usar **para** evitar fraude.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Modelo de dados feito | US-02.05 |

**Requisitos**
- IBAN validado pelo formato internacional (25 caracteres em Portugal, com dígitos de controlo).
- Comprovativo bancário obrigatório (PDF, JPG, PNG, HEIC).
- **Um IBAN novo só vale depois de validado.** Enquanto isso, os pagamentos vão para o IBAN antigo, ou
  ficam retidos se não houver nenhum.
- Quem valida: Via Media; no caso do motorista de frota com carro próprio, **a frota** (é ela que paga).
- O titular da conta bancária deve ser a própria pessoa ou empresa.

**Critérios de aceitação**
1. Dado um IBAN com dígito de controlo errado, então é recusado na hora.
2. Dado um IBAN novo pendente, quando há um pagamento, então ele vai para o IBAN antigo validado.
3. Dado a validação do IBAN novo, então os pagamentos seguintes usam o novo.

---

## E03 — Frota e motoristas

### US-03.01 · Registar motorista diretamente
> **Como** gestor da frota, **quero** registar os meus motoristas **para** os ligar aos carros.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-02.05 |

**Requisitos**
- Dados: nome, e-mail, telefone, NIF; indicar se tem **carro próprio**.
- O motorista recebe o link de ativação do app.
- Motorista de frota **sem carro próprio** não vê valores nem pagamentos.

**Critérios de aceitação**
1. Dado um motorista registado, então recebe o e-mail de ativação e aparece na lista da frota.
2. Dado um NIF que já tem conta noutra frota, então a frota vê **só o nome** e o caminho é o convite de
   transferência (US-03.06).

### US-03.02 · Convidar motoristas por link
> **Como** gestor da frota, **quero** gerar um link de convite **para** os motoristas se registarem sozinhos
> (por e-mail ou WhatsApp).

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-03.01 |

**Requisitos**
- Link com validade (padrão 7 dias) e uso limitado; pode ser enviado por e-mail ou copiado.
- Quem se regista pelo link fica ligado à frota como `FLEET_DRIVER`.
- Com carro próprio, o motorista também envia IBAN e comprovativo, validados pela **frota**.

**Critérios de aceitação**
1. Dado um link válido, quando o motorista se regista, então entra ligado à frota.
2. Dado um link expirado, então o registo é recusado com aviso.

### US-03.03 · Atribuir motorista a um veículo
> **Como** gestor da frota, **quero** indicar que motorista conduz cada carro **para** que ele receba as
> informações de instalação e partilhe o GPS.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-03.01, US-04.01 |

**Requisitos**
- Um motorista fica num só veículo; um veículo tem um motorista atribuído.
- A troca de motorista num carro em campanha é registada (quem conduzia em cada período).

**Critérios de aceitação**
1. Dado um motorista já atribuído a outro carro, quando o atribuo a este, então sai do anterior.

### US-03.04 · Editar e desligar motoristas
> **Como** gestor da frota, **quero** editar os dados dos motoristas e desligá-los da frota **para** manter a
> lista certa.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-03.01 |

**Critérios de aceitação**
1. Dado um motorista desligado, então perde o acesso aos dados da frota e o carro fica sem motorista.
2. Dado um motorista com carro em campanha, então a frota é avisada para atribuir outro.

### US-03.05 · Motorista de frota passa a independente
> **Como** motorista de frota, **quero** passar a independente quando abro atividade ou compro carro
> **para** receber diretamente.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-02.02 |

**Requisitos**
- Indica NIF, regime de IVA, IBAN e o carro (leva o carro próprio ou regista um novo).
- Se o carro estiver numa campanha, a passagem fica **agendada para o fim da campanha**.
- A Via Media valida o pedido.

**Critérios de aceitação**
1. Dado um carro em campanha, então a mudança só acontece depois do fim da campanha.

### US-03.06 · Transferência de motorista entre frotas
> **Como** frota nova, **quero** convidar um motorista pelo NIF **para** ele passar para a minha frota.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-03.01 |

**Requisitos**
- O motorista aceita no app; só então o contacto dele fica visível à frota nova.
- Carro em campanha: a transferência só vale no fim da campanha.
- Repasses pendentes ficam com a frota antiga.

**Critérios de aceitação**
1. Dado o convite, quando o motorista recusa, então nada muda e a frota nova não vê o contacto.

### US-03.07 · Independente associado a uma frota
> **Como** frota, **quero** associar motoristas independentes **para** os incluir nas minhas campanhas.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-03.01 |

**Requisitos**
- O independente continua independente e aceita a associação no app.
- Nas campanhas em que entra **pela frota**, quem recebe é a frota, que lhe faz o repasse (E18).
- Pode recusar convites de campanha sem consequências.

### US-03.08 · Motorista vê a sua instalação e a sua campanha
> **Como** motorista de frota, **quero** ver a data, a hora e o local da instalação e a campanha do meu
> carro **para** comparecer.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-03.03, E08 |

**Requisitos**
- Vê: campanha, marca, datas, local e hora da instalação e da remoção, regras de danos.
- **Não vê** valores, salvo motorista com carro próprio (vê o valor que a frota lhe paga e os repasses).
- Não aceita nem recusa campanhas (decide o gestor).

---

## E04 — Veículos e categorias

### US-04.01 · Registar veículo
> **Como** frota ou motorista independente, **quero** registar os meus carros **para** participar em
> campanhas.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Modelo de dados feito | US-02.05 |

**Requisitos**
- Dados: matrícula (`XX-XX-XX`, única na plataforma), marca e modelo (da lista de modelos aceites, com
  pesquisa), ano, tipo de carroçaria, distrito e concelho de origem, zona habitual de circulação, certificado
  de matrícula (frente e verso).
- Idade máxima: **8 anos** (6 para quem faz a categoria Black, a de luxo da Uber).
- Estado: `PENDING_DOCS` (à espera de documentos) → `ACTIVE` (todos aprovados) → `SUSPENDED`.
- Só carros `ACTIVE` participam e contam no inventário.

**Critérios de aceitação**
1. Dado uma matrícula já registada, então é recusada.
2. Dado um carro mais velho que o limite, então é recusado com o motivo.
3. Dado todos os documentos aprovados, então o carro passa a `ACTIVE` sozinho.

**❓ Pergunta ao dono — P3 (Quem pode participar):** idade máxima de 8 anos (6 no Black)? A "zona habitual
de circulação" conta para escolher as campanhas, ou basta distrito e concelho?
*Padrão:* 8 anos (6 no Black); zona habitual só informativa, o matching usa distrito e concelho.

### US-04.02 · Importar veículos por CSV
> **Como** gestor de frota grande, **quero** importar os carros de uma planilha **para** não os registar um
> a um.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-04.01 |

**Requisitos**
- Modelo de CSV para download; colunas: matrícula, marca, modelo, ano, carroçaria, distrito, concelho.
- Linhas válidas entram; as inválidas voltam num relatório com o erro de cada linha.
- Os documentos são enviados depois, carro a carro.

**Critérios de aceitação**
1. Dado um CSV com 10 linhas e 2 erradas, então 8 entram e recebo o relatório das 2.

### US-04.03 · Categorias automáticas
> **Como** Via Media, **quero** que o sistema atribua as categorias (Standard, Green, Plus, Premium) pela
> marca, modelo e ano **para** segmentar as campanhas sem trabalho manual.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Catálogo de modelos no banco | US-04.01 |

**Requisitos**
- Referência: tabela pública da Uber em Lisboa.
  - **Premium:** elegível para Comfort e/ou Black.
  - **Standard:** elegível pelo menos para UberX ou Uber Green; carros Premium também entram.
  - **Green:** 100% elétricos.
  - **Plus:** XL e monovolumes.
- Um carro pode fazer várias categorias e conta em cada uma no inventário.
- Na campanha, entra numa só categoria (a primeira pedida que coincide).
- Se a agência não tiver a função "Categorias" no plano, as campanhas dela são só Standard.

**Critérios de aceitação**
1. Dado um elétrico elegível para Comfort, então fica Standard, Green e Premium.

### US-04.04 · Pedir inclusão de modelo
> **Como** frota ou motorista, **quero** pedir a inclusão de um modelo que não está na lista **para** poder
> registar o meu carro.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-04.03 |

**Critérios de aceitação**
1. Dado o pedido, então a Via Media inclui o modelo com as categorias, ou recusa com motivo, e o pedinte é
   avisado.

### US-04.05 · Atualizar a lista de modelos da Uber
> **Como** Administração Via Media, **quero** comparar e aplicar a nova lista de modelos todos os meses
> **para** manter as categorias certas.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-04.03 |

**Requisitos**
- Aviso 30 dias após a última atualização.
- Upload do CSV novo; o sistema mostra o que entra, sai e muda antes de aplicar.
- Carros que perdem categoria não saem das campanhas em curso.

---

## E05 — Documentos e antifraude

### US-05.01 · Enviar documentos
> **Como** frota, independente ou agência, **quero** enviar os documentos pelo app **para** ter a conta e os
> carros validados.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Modelo de dados feito | US-02.01 |

**Requisitos**
- Documentos:
  - **veículo:** certificado de matrícula (frente e verso);
  - **motorista:** Cartão de Cidadão (documento de identidade português; frente e verso);
  - **empresa:** certidão permanente (registo comercial) e documento do gerente;
  - **quem recebe:** comprovativo do IBAN.
- O arquivo sobe direto para o armazenamento na nuvem; formatos PDF, JPG, PNG, HEIC.
- Estados: `UPLOADED` (enviado) → `VERIFYING` (em verificação) → `APPROVED` / `REJECTED` / `MANUAL_REVIEW`
  (revisão manual).

**Critérios de aceitação**
1. Dado o envio, então o documento fica `UPLOADED` e entra na verificação.
2. Dado um documento recusado, então o dono vê o motivo e pode reenviar.

**❓ Pergunta ao dono — P3 (Quem pode participar):** além destes, exige seguro, inspeção periódica e licença
TVDE? *Padrão:* não exige.

### US-05.02 · Verificação automática antifraude
> **Como** Via Media, **quero** que os documentos passem por uma análise automática de fraude **para**
> detetar documentos falsos ou adulterados.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-05.01 |

**Requisitos**
- Integração com um serviço externo de verificação de documentos.
- Pontuação alta: aprovação automática; baixa: recusa; intermédia: revisão manual.
- Sem o serviço contratado, todos os documentos vão para revisão manual (US-05.03).

### US-05.03 · Revisão manual de documentos
> **Como** Operações Via Media, **quero** uma fila de documentos para aprovar ou recusar **para** validar as
> contas e os carros.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-05.01 |

**Requisitos**
- Fila ordenada pelos mais antigos; ver o documento ao lado dos dados declarados.
- Recusa com motivo obrigatório.
- A Via Media pode decidir mesmo antes de a verificação automática acabar.

**Critérios de aceitação**
1. Dado a aprovação do último documento de um carro, então o carro passa a `ACTIVE`.
2. Dado uma recusa, então o dono é avisado com o motivo.


---

## E06 — Agência: clientes, instaladores e configurações

### US-06.01 · Registar marcas clientes
> **Como** agência, **quero** registar as marcas para quem trabalho **para** criar campanhas em nome delas.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Registo e lista feitos (T-02.05); falta a validação (T-08.02) | US-02.05 |

**Requisitos**
- Dados obrigatórios: nome, NIF e e-mail da marca.
- A marca nasce pendente de validação pela Via Media, mas a agência **já pode** criar campanhas para ela.
- A marca só acede à sua área (E13) depois de validada.
- O utilizador da marca recebe o convite de ativação.

**Critérios de aceitação**
1. Dado uma marca registada, então aparece na lista de clientes da agência e na fila "Validar contas".
2. Dado uma marca ainda não validada, quando o utilizador dela tenta entrar, então vê o aviso de validação
   pendente.

### US-06.02 · Registar instaladores
> **Como** agência, **quero** registar os instaladores pelo NIF **para** que vejam os carros das minhas
> campanhas.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ✅ Feito (T-02.06) | US-02.05 |

**Requisitos**
- Pesquisa pelo NIF: se o instalador já existe (trabalha para outra agência), é só ligado; senão é criado.
- O instalador só vê as agências e marcas que o registaram.
- Instalador é sempre registado por uma agência (ou marca direta), nunca por cadastro público.

**Critérios de aceitação**
1. Dado um instalador já ligado à agência A, quando a agência B o regista pelo NIF, então fica ligado às
   duas e cada uma só vê as próprias campanhas dele.

### US-06.03 · Padrões da empresa
> **Como** administrador da agência, **quero** definir os padrões das minhas campanhas **para** não os
> repetir a cada campanha.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-02.05 |

**Requisitos**
- Remoção pelo instalador (sim/não) e condições da remoção.
- Prazo de reclamação após a remoção (dias).
- Política de danos: "não aplicar em áreas com dano" ou "o instalador avalia cada caso".
- Os padrões preenchem as campanhas novas e podem ser alterados em cada campanha.

### US-06.04 · Marca branca
> **Como** administrador da agência, **quero** usar o meu logótipo e as minhas cores **para** apresentar a
> plataforma às marcas como minha.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-02.05 |

**Requisitos**
- Logótipo (PNG/SVG) e cor principal; aplicados na área da agência, na área das marcas clientes e no
  relatório final.

---

## E07 — Campanhas

### US-07.01 · Criar campanha (rascunho)
> **Como** agência, **quero** criar uma campanha com todos os dados **para** depois a publicar.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Modelo de dados feito | US-06.01 |

**Requisitos**
- Dados:
  - marca (da lista de clientes, ou a própria, se for marca direta), título e logótipo;
  - **valor por carro por mês, sem IVA** (o que o participante recebe);
  - plano de pagamento: **único** (numa data) ou **mensal** (num dia fixo do mês);
  - período: início e fim;
  - **zonas**, cada uma com a sua quantidade de carros: distrito (com concelhos excluídos), concelho ou o
    país inteiro. Quantidade total = soma das zonas;
  - categorias (Standard, Green, Plus, Premium);
  - público: frotas e independentes, só frotas ou só independentes;
  - locais de aplicação (portas dianteiras, portas traseiras, guarda-lamas dianteiros, tejadilho, para-brisas,
    vidro traseiro, interior; no interior, que itens);
  - tamanho do vinil (S, M, L);
  - km mínimos por dia (opcional);
  - data, hora e morada da **instalação**; data, hora e morada da **remoção** (opcional);
  - remoção pelo instalador (sim/não), regras de instalação (lista a conferir), política de danos, prazo de
    reclamação (vêm dos padrões, US-06.03);
  - condições específicas (texto livre).
- Instalação antes do início; remoção depois do fim; fim depois do início.
- Estado inicial `DRAFT` (rascunho), editável à vontade.

**Critérios de aceitação**
1. Dado zonas que somam 30 carros, então a campanha fica com 30 vagas.
2. Dado uma data de instalação depois do início, então é recusada.
3. Dado um rascunho, então não é visível para frotas e motoristas.

**❓ Pergunta ao dono — P4 (Campanhas):** o valor por carro é único por campanha, ou varia por zona e
categoria? *Padrão:* único.

### US-07.02 · Sugestão de preço
> **Como** agência, **quero** ver um valor sugerido por carro **para** propor um preço justo à marca.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | 🟡 Regras de preço no banco | US-07.01 |

**Requisitos**
- Fórmula: `base da categoria × fator da cidade × fator dos locais × fator do tamanho × meses × (1 − desconto
  de duração)`.
- Valores iniciais (configuráveis pela Via Media): base mensal Standard €110, Green €135, Premium €150,
  Plus €160; Lisboa ×1,15, Porto ×1,10, Faro ×1,05, Setúbal ×1,00, Braga/Coimbra/Aveiro ×0,95,
  Leiria ×0,90; portas ×0,5 cada par, guarda-lamas ×0,3, tejadilho ×0,6, para-brisas ×0,3, vidro traseiro
  ×0,4, interior ×0,5 (somam-se); S ×0,85, M ×1,00, L ×1,25; desconto de 5% a partir de 3 meses e 10% a
  partir de 6.
- Com várias categorias vale a mais cara; com várias zonas vale a cidade de maior fator.
- Mostra também: total por carro, total dos participantes e custo de gestão Via Media (plano × carros × meses).

**Critérios de aceitação**
1. Dado Standard, Lisboa, portas dianteiras e traseiras, tamanho M, 3 meses, então a sugestão segue a fórmula
   e mostra o detalhe do cálculo.

### US-07.03 · Publicar campanha
> **Como** agência, **quero** publicar a campanha **para** que frotas e motoristas elegíveis participem.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-07.01 |

**Requisitos**
- Só agências e marcas validadas publicam.
- Ao publicar:
  - os termos ficam **congelados** (snapshot do contrato com hash);
  - o **preço do plano** em vigor fica fixo na campanha;
  - a campanha passa a `OPEN` (aberta a inscrições).
- Depois de publicada, os termos não mudam.

**Critérios de aceitação**
1. Dado a publicação, então o snapshot e o hash ficam guardados e não podem ser alterados.
2. Dado uma mudança de plano da agência depois, então esta campanha mantém o preço congelado.

**❓ Pergunta ao dono — P4 (Campanhas):** a Via Media aprova a campanha antes de ela ser publicada?
*Padrão:* sem aprovação. **A Via Media ganha só com o plano**, sem percentagem sobre a campanha?
*Padrão:* só o plano.

### US-07.04 · Divulgação aos participantes elegíveis
> **Como** sistema, **quero** avisar as frotas e os independentes com carros elegíveis **para** preencher as
> vagas depressa.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-07.03 |

**Requisitos**
- Elegível: conta aprovada, carro `ACTIVE`, categoria pedida, origem na zona, **sem outra campanha no mesmo
  período** (da instalação à remoção) e dentro do público escolhido.
- Avisos ordenados pela **reputação** (E21).
- Canais: notificação no app e e-mail.
- Cada participante só vê as campanhas abertas para as quais tem carros elegíveis, e as que já participa.

**Critérios de aceitação**
1. Dado uma campanha só para frotas, então nenhum independente é avisado nem a vê.
2. Dado um carro já reservado noutra campanha com período sobreposto, então esse carro não conta.

### US-07.05 · Alterar campanha publicada
> **Como** agência, **quero** corrigir uma campanha publicada (por exemplo, o local da instalação) **para**
> não ter de a cancelar.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-07.03 |

**❓ Pergunta ao dono — P4 (Campanhas):** depois de publicada, a campanha pode ser alterada (todos aceitam
de novo)? *Padrão:* **não pode**; a agência cancela e cria outra. Se o dono aprovar a alteração: gera novo
snapshot, avisa todos os participantes e quem não aceitar os novos termos em 48 h perde a vaga sem
penalidade.

### US-07.06 · Cancelar campanha
> **Como** agência, **quero** cancelar uma campanha antes de começar **para** desistir de uma ação que não
> vai acontecer.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-07.03 |

**Requisitos**
- Permitido de `DRAFT` até `INSTALLING` (antes de a campanha ficar ativa).
- Motivo obrigatório; todas as reservas são libertadas e os participantes avisados.
- Nenhuma cobrança do plano, pois ela só começa com a campanha ativa.

**Critérios de aceitação**
1. Dado uma campanha `ACTIVE`, quando a agência tenta cancelar, então é recusado.
2. Dado o cancelamento, então todos os carros reservados ficam livres para outras campanhas.

**❓ Pergunta ao dono — P4 (Campanhas):** cancelar tem multa para a agência ou compensação para os
participantes? *Padrão:* sem multa até a instalação.

### US-07.07 · Ciclo de vida automático da campanha
> **Como** sistema, **quero** mudar o estado da campanha nas datas certas **para** que todos vejam a
> situação real.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Estados definidos | US-07.03 |

**Requisitos**
- `DRAFT` → `PUBLISHED` → `OPEN` ⇄ `FILLED` (todas as vagas reservadas; volta a `OPEN` se libertar uma) →
  `INSTALLING` (no dia da instalação) → `ACTIVE` (**quando o instalador dá baixa em todos os carros**) →
  `REMOVING` (dia seguinte ao fim) → `COMPLETED` (todos os carros concluídos). `CANCELLED` até `INSTALLING`.
- Tarefas agendadas que sobrevivem a reinícios e não correm em duplicado.

**Critérios de aceitação**
1. Dado a última vaga reservada, então a campanha passa a `FILLED`; dado uma vaga libertada, volta a `OPEN`.
2. Dado a baixa do último carro na instalação, então a campanha passa a `ACTIVE`.

---

## E08 — Participação, aceite e reserva

### US-08.01 · Ver campanhas disponíveis
> **Como** frota ou independente, **quero** ver as campanhas para as quais tenho carros elegíveis **para**
> escolher em quais participar.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-07.04 |

**Requisitos**
- Mostra: agência, marca, valor por carro por mês (e o valor com IVA que vou receber, se aplicável),
  período, zonas, vagas livres por zona, local e data da instalação e da remoção, locais de aplicação,
  condições, política de danos e quantos carros meus são elegíveis.

### US-08.02 · Participar: aceitar os termos e indicar as matrículas
> **Como** frota ou independente, **quero** aceitar as condições e indicar os carros **para** reservar as
> vagas.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Proteção contra dupla reserva no banco | US-08.01 |

**Requisitos**
- Passos: 1) oferta ("disponibilizo 20 veículos"); 2) **aceite dos termos**; 3) **indicação das
  matrículas** exatas (pesquisa e "selecionar tudo"); 4) **reserva** (cada carro fica `RESERVED`).
- Os passos 2 a 4 são feitos de uma vez: ou tudo fica gravado, ou nada.
- O aceite guarda: hash do snapshot, versão, IP, aparelho, quem aceitou e quando.
- O independente participa sempre com o próprio carro (indicado automaticamente).
- **Sem overbooking (reserva acima das vagas).** A reserva é recusada se:
  - os termos não estiverem aceites;
  - houver mais matrículas que as oferecidas, ou matrículas repetidas;
  - a campanha não estiver `OPEN` ou as inscrições já tiverem fechado;
  - faltarem vagas **no total ou na zona** do carro;
  - o carro não for da conta, não estiver `ACTIVE`, não fizer a categoria, estiver fora da zona ou já estiver
    reservado noutra campanha com período sobreposto.

**Critérios de aceitação**
1. Dado 2 frotas a reservar a última vaga ao mesmo tempo, então só uma consegue.
2. Dado 50 vagas no Porto, quando indico carros de Lisboa, então são recusados.
3. Dado um erro em qualquer carro, então nenhum carro fica reservado.

**❓ Pergunta ao dono — P5 (Aceite e vagas):**
- O aceite pode ser um clique registado, ou precisa de assinatura com Chave Móvel Digital (assinatura digital
  oficial do governo português)? *Padrão:* clique registado.
- As vagas vão para quem chega primeiro, ou quem tem melhor histórico tem prioridade? *Padrão:* primeiro a
  chegar.
- O motorista da frota também precisa aceitar, ou só o gestor? *Padrão:* só o gestor.

### US-08.03 · Convite de campanha ao independente associado
> **Como** frota, **quero** incluir carros de independentes associados **para** completar as minhas
> vagas, e **como** independente associado **quero** aceitar ou recusar no app.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-03.07, US-08.02 |

**Requisitos**
- O carro do associado não é reservado logo: segue como convite; ao aceitar, entra na participação da
  frota (quem recebe é a frota). Recusar não tem consequências.

### US-08.04 · Desistir antes da instalação
> **Como** frota ou independente, **quero** desistir de um carro antes da instalação **para** libertar a vaga
> quando não posso cumprir.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-08.02 |

**Requisitos**
- Motivo obrigatório (mínimo 10 caracteres).
- A vaga é libertada e reaberta; a campanha volta a `OPEN` se estava `FILLED`.
- Vai para análise da Via Media (E21).

**❓ Pergunta ao dono — P11 (Penalidades):** a desistência antes da instalação tem multa ou outra
consequência além do histórico? *Padrão:* só desce a reputação.

### US-08.05 · Retirar matrículas sem resposta
> **Como** agência, **quero** retirar carros que não confirmaram **para** reabrir as vagas a outros.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-09.01 |

**Critérios de aceitação**
1. Dado um carro `AWAITING_CONFIRMATION` (à espera de confirmação), quando a agência o retira, então a vaga
   reabre e o participante é avisado.

---

## E09 — Confirmações, substitutos e fecho das inscrições

### US-09.01 · Pedido de confirmação antes da instalação
> **Como** sistema, **quero** pedir a confirmação de cada carro antes da instalação **para** reduzir os
> no-shows (carros que não aparecem).

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-08.02 |

**Requisitos (padrão do protótipo)**
- **72 h antes:** pedido de confirmação ao gestor da frota ou ao independente (o motorista de frota não
  decide), com o lembrete da regra de danos: "o vinil não é aplicado em áreas com amolgadelas ou riscos".
  - "Sim": carro `CONFIRMED`.
  - "Não": a vaga é libertada e reaberta.
- **48 h antes sem resposta:** a vaga é libertada automaticamente e reaberta; as contas com carros
  elegíveis recebem o aviso "Vaga aberta".
- Carro de frota fica confirmado logo que o gestor o indica (não passa pelas 72 h).
- Plano da agência sem a função "No-show": os carros não passam pela confirmação.

**Critérios de aceitação**
1. Dado um carro sem resposta às 48 h, então passa a `RELEASED` (libertado) e a vaga reabre.
2. Dado a resposta "sim", então o carro fica `CONFIRMED`.

**❓ Pergunta ao dono — P6 (Confirmações):** o Fluxo pede confirmação 48 h e 24 h antes; o protótipo usa
72 h / 48 h / 24 h. Qual fica? *Padrão:* 72 h / 48 h / 24 h.

### US-09.02 · Substitutos
> **Como** frota ou independente elegível, **quero** ser avisado de vagas reabertas **para** substituir um
> carro que saiu.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-09.01 |

**Requisitos**
- A vaga reaberta pode ser reservada por **qualquer conta elegível**, por ordem de chegada (US-08.02).
- O carro novo guarda a ligação ao carro que substituiu.

**❓ Pergunta ao dono — P6 (Confirmações):** a vaga perdida vai para qualquer participante, ou a mesma frota
tem prioridade? *Padrão:* qualquer participante.

### US-09.03 · Fecho das inscrições e lembrete final
> **Como** sistema, **quero** fechar as inscrições 24 h antes e enviar o lembrete final **para** que a
> instalação aconteça com os carros certos.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-09.01 |

**Requisitos**
- **24 h antes:** as inscrições fecham; a campanha segue com os carros que tiver.
- Lembrete com data, hora e morada da instalação a cada participante e motorista; carros `CONFIRMED`
  passam a `FINAL_CONFIRMED`.
- Os carros aparecem na lista do instalador.
- A agência é avisada se faltarem carros.

**Critérios de aceitação**
1. Dado o fecho, quando alguém tenta reservar, então é recusado.
2. Dado 28 carros de 30, então a agência recebe o aviso de que faltam 2.

---

## E10 — Instalação

### US-10.01 · Lista de carros do instalador
> **Como** instalador, **quero** ver os carros a instalar por agência e campanha **para** organizar o dia.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-06.02, US-09.03 |

**Requisitos**
- Navegação: empresa → campanha → matrícula.
- O carro aparece 24 h antes, com data, hora, morada, locais de aplicação, tamanho e regras.
- O instalador não vê valores, nem nome ou contacto do motorista.
- Botão "O carro não compareceu" no topo de cada carro.

### US-10.02 · Fotos antes da instalação
> **Como** responsável pelas fotos, **quero** fotografar as áreas onde vai o vinil antes de aplicar **para**
> provar o estado da pintura.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Modelo de prova de captura no banco | US-10.01 |

**Requisitos**
- Fotos **só pela câmara do app**, nunca da galeria, enviadas com **prova de captura**:
  - código de uso único pedido ao servidor, com validade curta (impede reutilizar fotos);
  - hash da imagem;
  - hora da captura e hora do servidor: diferença maior que 10 min → **marcada para revisão**;
  - GPS: sem GPS, ou a mais de 3 km do local esperado → marcada; localização simulada → marcada;
  - assinatura do aparelho.
- Ângulos: frente, traseira, lateral esquerda, lateral direita, detalhe. Tipos: antes da instalação, depois
  da instalação, dano, antes da remoção, depois da remoção.
- Sem internet: a foto fica guardada no app com a prova e envia quando houver ligação.

**Critérios de aceitação**
1. Dado uma foto da galeria, então o app não a aceita.
2. Dado uma foto a 5 km do local da instalação, então é aceite mas marcada para revisão.

**❓ Pergunta ao dono — P7 (Instalação e danos):** quem tira as fotos antes: o **motorista** (e alguém aprova
antes de o instalador ser autorizado, como diz o Fluxo) ou o **instalador** no local? *Padrão:* o instalador,
no local.

### US-10.03 · Conferir o carro e registar danos
> **Como** instalador, **quero** conferir o estado do carro e as regras da campanha e registar danos **para**
> decidir se aplico o vinil.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-10.02 |

**Requisitos**
- Lista das regras da campanha com "Selecionar tudo".
- Cada dano: descrição e foto própria; **só a agência vê os danos**.
- Política "não aplicar em áreas com dano": o carro passa a `REJECTED_DAMAGE` (recusado por dano) e não é
  instalado.
- Política "o instalador avalia": pode aplicar, com o dano registado.

**Critérios de aceitação**
1. Dado a política "não aplicar" e um dano na área, quando registo o dano, então o carro fica
   `REJECTED_DAMAGE` e a vaga deixa de contar.

### US-10.04 · Confirmar a instalação
> **Como** instalador, **quero** confirmar a aplicação com fotos depois **para** dar baixa no carro.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-10.03 |

**Requisitos**
- Fotos "depois" de cada local, com prova de captura; carro passa a `INSTALLED`.
- A baixa do **último** carro (instalado, recusado por dano ou não compareceu) **inicia a campanha**
  (`ACTIVE`), avisa a agência, a marca e os participantes e inicia a cobrança do plano.

**Critérios de aceitação**
1. Dado 30 carros, quando o último recebe baixa, então a campanha fica `ACTIVE`.
2. Dado cada instalação, então a agência e a marca recebem "instalação concluída".

### US-10.05 · Carro não compareceu (no-show)
> **Como** instalador, **quero** marcar que o carro não apareceu **para** fechar a lista.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-10.01 |

**Requisitos**
- O carro passa a `NO_SHOW`, a vaga deixa de contar, a reputação da conta desce e o caso vai para a
  Via Media (E21). A agência acompanha a taxa de no-show.

**❓ Pergunta ao dono — P11 (Penalidades):** além da reputação, há multa? Quantos no-shows levam a aviso,
suspensão ou bloqueio? *Padrão:* só desce a reputação; a Via Media decide manualmente.

### US-10.06 · Quem contrata e paga o instalador
> **Como** agência, **quero** saber como o instalador é pago **para** planear o custo da campanha.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-06.02 |

**❓ Pergunta ao dono — P7 (Instalação e danos):** quem contrata e paga o instalador: a agência ou a Via
Media? *Padrão:* a agência, **fora da plataforma** (a plataforma não processa pagamentos ao instalador).


---

## E11 — Execução da campanha

### US-11.01 · Consentimento de localização
> **Como** motorista, **quero** autorizar a partilha da minha localização durante a campanha **para** que os
> km sejam contados, sabendo para que serve.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Modelo de consentimento no banco | US-10.04 |

**Requisitos**
- Texto claro: para que serve, quem vê (posição com atraso e sem identificar o motorista), por quanto tempo.
- O consentimento vale **só durante a campanha** e pode ser retirado a qualquer momento no app.
- Fica registado: versão do texto, data, hora e aparelho.

**Critérios de aceitação**
1. Dado o consentimento retirado, então o app deixa de enviar a localização e o motorista, a frota e a Via
   Media são avisados.

**❓ Pergunta ao dono — P8 (Localização):** a partilha é obrigatória durante toda a campanha? *Padrão:* sim;
sem ela os km deixam de contar.

### US-11.02 · Envio da localização e km percorridos
> **Como** sistema, **quero** receber os pontos de GPS e calcular os km **para** mostrar à agência e à marca.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Tabelas de pontos e km por dia | US-11.01 |

**Requisitos**
- O app envia os pontos em lote, também em segundo plano.
- Pontos recusados (antifraude): velocidade acima de **200 km/h** entre pontos, precisão pior que **100 m**,
  localização simulada, pontos fora de ordem.
- Km calculados por dia, por matrícula e por concelho percorrido; última posição guardada para o mapa.
- Só conta se o plano da agência tiver a função "Km" (a Via Media vê sempre).

**Critérios de aceitação**
1. Dado dois pontos que implicam 300 km/h, então o segundo é recusado.
2. Dado um dia de pontos válidos, então os km do dia ficam somados por matrícula e por concelho.

**❓ Pergunta ao dono — P8 (Localização):** o pagamento depende dos km, ou eles servem só para o relatório?
*Padrão:* só relatório. **E se a campanha tiver km mínimos por dia** e o carro não cumprir? *Padrão:* só
fica registado no relatório e na reputação.

### US-11.03 · Aviso de localização desligada
> **Como** sistema, **quero** avisar quando um carro em campanha deixa de enviar localização **para** que o
> problema seja resolvido.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-11.02 |

**Critérios de aceitação**
1. Dado um carro sem pontos há 24 h durante a campanha, então o motorista, a frota e a Via Media recebem o
   aviso "os km deixaram de contar".

### US-11.04 · Comunicar incidente
> **Como** motorista, frota ou independente, **quero** comunicar um problema com o carro ou o vinil **para**
> que a Via Media resolva.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-10.04 |

**Requisitos**
- Tipos: acidente, dano no vinil, substituição do carro, imobilização, avaria, outro.
- Descrição e fotos (pela câmara do app); o carro passa a `INCIDENT`.
- A Via Media resolve: o carro volta a `ACTIVE` ou passa a `REMOVED` (retirado).
- A agência é avisada.

**Critérios de aceitação**
1. Dado um incidente aberto, então o carro aparece como "em incidente" no painel da agência.

### US-11.05 · Desistir durante a campanha
> **Como** frota ou independente, **quero** sair de uma campanha a decorrer **para** comunicar que não posso
> continuar.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-10.04 |

**Requisitos**
- Motivo obrigatório (mínimo 10 caracteres) e **comprovativo** (ficheiro, captura de ecrã) **ou declaração
  escrita** (mínimo 20 caracteres).
- O carro passa a `INCIDENT`; a desistência vai para análise da Via Media: aceite, alerta de suspensão ou
  bloqueio (E21).
- A justificação **não impede** a Via Media de suspender ou bloquear a conta.

**Critérios de aceitação**
1. Dado uma desistência sem comprovativo nem declaração, então é recusada.

**❓ Pergunta ao dono — P11 (Penalidades):** que consequência tem a desistência durante a campanha? *Padrão:*
a Via Media decide caso a caso. **P9 (Pagamentos):** recebe proporcional aos dias que rodou? *Padrão:* não há
proporcional; recebe as prestações cujas datas já passaram.

---

## E12 — Remoção, encerramento e relatório

### US-12.01 · Fim da campanha e remoção
> **Como** sistema, **quero** encerrar a campanha no fim do período e organizar a remoção **para** fechar o
> ciclo.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-07.07 |

**Requisitos**
- Dia seguinte ao fim: campanha `REMOVING`; todos avisados ("campanha terminada").
- Se houver remoção pela plataforma: os carros aparecem ao instalador com data, hora e local.
- Sem remoção na plataforma: os carros passam a `COMPLETED` no fim do prazo de reclamação.

### US-12.02 · Confirmar a remoção
> **Como** instalador, **quero** confirmar a remoção com fotos **para** provar o estado do carro depois de
> retirar o vinil.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-12.01 |

**Requisitos**
- Fotos antes e depois da remoção, com prova de captura; carro passa a `REMOVED`.
- Danos encontrados na remoção registados com foto.

### US-12.03 · Reclamação de danos após a remoção
> **Como** frota ou independente, **quero** reclamar de danos na pintura causados pelo vinil ou pela remoção
> **para** ser compensado.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-12.02 |

**Requisitos**
- Só dentro do **prazo de reclamação** da campanha; descrição e fotos pela câmara do app.
- Comparação automática com as fotos antes da instalação e depois da remoção.
- Fim do prazo sem reclamação: carro `COMPLETED`, pagamento final disponível e reputação +1.

**❓ Pergunta ao dono — P7 (Instalação e danos):** quem responde pelos danos na pintura e em quanto tempo o
motorista pode reclamar? *Padrão:* a agência responde; prazo definido pela agência em cada campanha
(US-06.03); a plataforma só regista a reclamação e as provas.

### US-12.04 · Relatório final
> **Como** agência e marca, **quero** um relatório final da campanha **para** apresentar os resultados.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-12.01 |

**Requisitos**
- Disponível quando todos os carros estão concluídos; exportável em PDF com a marca branca da agência.
- Conteúdo: carros contratados, instalados e ativos; matrículas; fotos da instalação; datas; km totais e por
  matrícula; concelhos percorridos (agregados); dias de campanha; no-shows e incidentes.
- A versão da marca **não** mostra frotas, motoristas nem valores dos participantes.

---

## E13 — Área do anunciante (marca)

### US-13.01 · Acompanhar a campanha
> **Como** marca, **quero** acompanhar as minhas campanhas **para** confirmar que estão a ser executadas.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-06.01, US-10.04 |

**Requisitos**
- Só leitura, com a marca branca da agência; só depois de a Via Media validar a marca.
- Vê: datas de início e de conclusão, vagas (contratadas, confirmadas, instaladas, ativas, pendentes),
  no-shows, km por matrícula e total, cidades percorridas, dias restantes.
- **Não vê:** contrato, frotas, motoristas, valores pagos aos participantes, margem da Via Media.

**❓ Pergunta ao dono — P8 (Localização):** a marca vê a matrícula e o trajeto de cada carro, ou só os km e os
concelhos? *Padrão:* vê a matrícula e os km.

### US-13.02 · Mapa da campanha
> **Como** marca, **quero** ver os carros no mapa **para** acompanhar a presença da campanha na rua.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-11.02 |

**Requisitos**
- Posição **com atraso de 1 h** e **sem identificar o motorista** (RGPD).

### US-13.03 · Fotos dos carros
> **Como** marca, **quero** ver as fotos depois da instalação **para** confirmar a aplicação correta.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-10.04 |

**Requisitos**
- Fotos por matrícula, em cópias **sem metadados pessoais** (sem GPS nem dados do aparelho).

### US-13.04 · Notificações da marca
> **Como** marca, **quero** ser avisada dos marcos da campanha **para** não ter de entrar todos os dias.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | E19 |

**Requisitos**
- E-mail e app: instalação de cada carro concluída, **início efetivo** da campanha, **fim** da campanha,
  relatório final disponível, lembrete do pagamento à agência (E16).

---

## E14 — Painel da agência

### US-14.01 · Painel geral
> **Como** agência, **quero** ver os números de todas as minhas campanhas **para** gerir a operação.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ✅ | E07 a E11 |

**Requisitos**
- Taxa de no-show, tempo médio para preencher as vagas, carros ativos, km totais.

### US-14.02 · Painel da campanha
> **Como** agência, **quero** ver o detalhe de cada campanha **para** agir quando algo corre mal.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | E07 a E11 |

**Requisitos**
- Confirmações; carros sem resposta (com botão para retirar, US-08.05); vagas por preencher; funil
  (avisados → ofertas → aceites → atribuídos); km por matrícula; mapa; fotos por matrícula; danos;
  incidentes; atividade; contrato; recibos em ZIP (arquivo compactado).
- Vê matrícula, categoria, zona e estado de cada carro, **nunca** o nome ou o contacto do motorista.

### US-14.03 · Inventário potencial
> **Como** agência, **quero** ver quantos carros existem por região e categoria **para** vender campanhas
> às marcas antes de as criar.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ✅ | US-04.03 |

**Requisitos**
- Contagem de carros `ACTIVE` de contas aprovadas por distrito, concelho e categoria; **nunca** matrículas.
- Km históricos por zona.

---

## E15 — Pagamentos aos participantes

> **Fluxo do dinheiro:** a agência paga à Via Media o valor dos participantes de cada prestação (pacote
> "com pagamentos") e a Via Media paga as frotas e os independentes. No pacote "só plataforma", a agência
> paga diretamente aos participantes. A frota faz depois o repasse ao motorista (E18).

### US-15.01 · Prestações da campanha
> **Como** sistema, **quero** gerar as prestações de cada participante **para** saber quanto e quando pagar.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ✅ Prestações dos participantes calculadas do plano da campanha (T-04.04) e as da agência à Via Media geradas quando a campanha fica ativa (PA-05, T-02.10) | US-10.04 |

**Requisitos**
- Plano **único**: uma prestação com o valor da campanha inteira. Plano **mensal**: uma por mês, no dia fixo
  (se o mês tiver menos dias, vale o último).
- Valor por carro × carros instalados do participante.
- **IVA (imposto sobre o consumo):**
  - frota: fatura-recibo **com +23%**;
  - independente em regime normal: recibo verde **com +23%**;
  - independente isento de IVA: recibo verde **sem IVA**.
- A transferência leva sempre o valor com IVA que a pessoa faturou.
- 48 h antes: aviso "prepare o documento de pagamento"; no dia: "já pode enviar o recibo".

**Critérios de aceitação**
1. Dado uma campanha de €70/mês, então o independente isento recebe €70 e a frota recebe €86,10 por carro.

**❓ Pergunta ao dono — P2 (Fiscal) ⚖️:**
- O motorista presta **serviço de publicidade** ou **cede espaço no carro**?
- Quem paga tem de **reter IRS** (imposto de renda de pessoa física em Portugal) do motorista?
- O recibo verde ou a fatura-recibo é emitido em nome da **Via Media** ou da **agência**?

*Padrão:* emitido em nome de quem paga; sem retenção de IRS. **Este módulo depende desta resposta.**

### US-15.02 · Pedir o pagamento
> **Como** frota ou independente, **quero** pedir o pagamento enviando o recibo **para** receber pela
> campanha.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Lado de quem recebe feito (T-04.04); faltam as fotos (RNF-07) e o pagamento (T-08.09) | US-15.01 |

**Requisitos**
- Condições: ser frota ou independente; ter pelo menos um carro instalado na campanha; campanha ativa, em
  remoção ou concluída; **IBAN validado**; data da prestação já chegou.
- Envia o **recibo verde** ou a **fatura-recibo** (PDF, JPG, PNG, HEIC) com o valor certo e o NIF de quem
  paga.
- Envia **fotos atuais de cada lado com vinil**, pela câmara do app, com prova de captura (também servem de
  prova mensal de que o vinil continua aplicado).
- Estados: `REQUESTED` → `AWAITING_INVOICE` → `INVOICE_UPLOADED` → `INVOICE_VALID` → `APPROVED` → `PAID`;
  pode ir para `REJECTED` (volta a `INVOICE_UPLOADED` com o recibo corrigido) e `FAILED` (volta a `APPROVED`).

**Critérios de aceitação**
1. Dado um IBAN ainda não validado, então o pedido é recusado com o motivo.
2. Dado uma prestação futura, então o pedido é recusado.

**❓ Pergunta ao dono — P9 (Pagamentos):** o participante pede a **cada 30 dias** (Fluxo) ou nas **datas fixas**
da campanha (protótipo)? Precisa de **fotos atuais**? *Padrão:* datas fixas, com fotos atuais.

### US-15.03 · Conferir o recibo
> **Como** Financeiro Via Media (ou a agência, no pacote "só plataforma"), **quero** conferir o recibo
> **para** aprovar só documentos certos.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Lado da agência no pacote "só plataforma" feito (T-02.10); falta o Financeiro (T-08.09) e abrir a conversa em Problemas ao recusar | US-15.02 |

**Requisitos**
- Conferir: NIF do emissor, NIF de quem paga, valor, IVA conforme o regime, fotos atuais.
- **Recusa:** motivo obrigatório; abre logo uma conversa em "Problemas" (US-15.07); o participante reenvia o
  documento corrigido no mesmo pedido.
- **Aceite:** pagamento disponibilizado em **até 5 dias úteis**.

**Critérios de aceitação**
1. Dado uma recusa, então o participante recebe o motivo e consegue reenviar no mesmo pedido.

### US-15.04 · Só pagar depois de receber da agência
> **Como** Via Media, **quero** só pagar uma prestação depois de a agência me ter pago essa prestação
> **para** nunca adiantar dinheiro.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-16.02 |

**Critérios de aceitação**
1. Dado uma prestação aprovada sem o pagamento da agência, então não aparece como "pronta a pagar".
2. Dado o pagamento da agência registado, então passa a "pronta a pagar".

**❓ Pergunta ao dono — P9 (Pagamentos):** a Via Media só paga depois de receber, mesmo que a agência atrase?
*Padrão:* sim. **P1 (Legalidade) ⚖️:** receber e repassar dinheiro de terceiros pode exigir licença do Banco
de Portugal (banco central português). *Padrão:* o pacote "com pagamentos" espera pelo parecer; o pacote
"só plataforma" funciona já.

### US-15.05 · Pagar em lote (arquivo SEPA)
> **Como** Financeiro Via Media, **quero** gerar um arquivo com várias transferências **para** pagar todos de
> uma vez no banco.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 SEPA XML dos pagamentos diretos da agência feito (T-02.10); falta o lote da Via Media com CSV e comprovativo (T-08.09) | US-15.04 |

**Requisitos**
- Seleciona os pagamentos prontos e gera o **SEPA XML** (`pain.001.001.03`) e um CSV (separador `;`,
  vírgula decimal, compatível com o Excel português).
- Importa o XML no banco; **gerar o lote já conta como pago**; depois anexa o comprovativo do banco.
- Pagamento **avulso** (fora do lote): marcar como pago, um ou vários, com comprovativo.
- O participante é avisado em cada passo.
- Agências com a função "Pagamentos em lote" também geram o XML para os seus pagamentos diretos.

**Critérios de aceitação**
1. Dado 3 pagamentos selecionados, então o XML tem 3 transferências com os IBAN validados.

### US-15.06 · Comprovativos e exportações
> **Como** qualquer parte que paga ou recebe, **quero** ver todos os comprovativos num só lugar **para**
> conferir a contabilidade.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-15.05 |

**Requisitos**
- Por fluxo: marca→agência, agência→Via Media, lote Via Media, Via Media avulso, agência→participante.
- Recibos por campanha em ZIP; lote em XML e CSV.
- Conta bloqueada continua a ver o que ainda tem a receber.

### US-15.07 · Problemas com pagamentos
> **Como** quem recebeu, **quero** reportar um problema com um pagamento **para** resolvê-lo com quem pagou.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | 🟡 Modelo de dados feito | US-15.05 |

**Requisitos**
- Motivos: não recebi, valor diferente, outro (ou recibo recusado, aberto por quem paga).
- Conversa entre as duas partes, mensagens até 2000 caracteres, com anexos (por exemplo, o extrato).
- Qualquer lado pode pedir ajuda à Via Media, que entra na conversa e decide.
- Estados: `OPEN` → `ANSWERED` → `ESCALATED` → `RESOLVED` (com nota de resolução).
- Vale para pagamentos ao participante, entre empresas e repasses.


---

## E16 — Pagamentos entre empresas e cobrança do plano

### US-16.01 · Pagamento da marca à agência (registo)
> **Como** agência, **quero** registar quanto e quando a marca me paga **para** acompanhar o recebimento, e
> **como** marca **quero** ser lembrada e marcar como pago.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | 🟡 Lado da agência feito (T-02.09); falta o lado da marca (T-03.03) | US-06.01 |

**Requisitos**
- **Só registado**: o dinheiro não passa pela plataforma.
- A agência indica valor e data; a marca é avisada 3 dias antes e no dia; marca como pago com o comprovativo
  da transferência.
- Estados: `PENDING` → `PAID`; passa a `OVERDUE` (em atraso) no dia seguinte à data se ninguém marcou.

### US-16.02 · Pagamento da agência à Via Media (valor dos participantes)
> **Como** agência no pacote "com pagamentos", **quero** pagar à Via Media o valor dos participantes de cada
> prestação **para** que eles recebam.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Lado da agência feito (T-02.10): prestações, baixa com comprovativo, lembretes e atraso; falta o lado da Via Media (T-08.08) | US-15.01 |

**Requisitos**
- Valor de cada prestação = soma do que os participantes vão receber, com IVA.
- A agência dá baixa com o comprovativo e fica logo recebido; se o dinheiro não entrar, a Via Media reporta
  um problema (US-15.07).
- Lembretes antes da data e aviso de atraso.

**Critérios de aceitação**
1. Dado a baixa da agência, então as prestações correspondentes dos participantes ficam prontas a pagar.

### US-16.03 · Cobrança do plano às agências
> **Como** Financeiro Via Media, **quero** cobrar às agências o plano por carro ativo por mês **para** receber
> pela plataforma.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Faturas geradas e baixa da agência com comprovativo (T-02.10, PA-06); falta o lado da Via Media (T-08.08) | US-10.04, E17 |

**Requisitos**
- Começa quando a campanha fica **ativa**, nas **mesmas datas** das prestações aos participantes.
- Valor = preço do plano congelado na campanha × carros ativos × meses do período.
- Fatura emitida pela Via Media; a agência dá baixa com comprovativo.

**❓ Pergunta ao dono — P10 (Preço):** quanto custam os planos e o que cada um inclui? Há mensalidade mínima ou
taxa de adesão? *Padrão:* €3 / €5 / €8 por carro por mês, sem mínimo nem adesão.

---

## E17 — Planos

### US-17.01 · Gerir planos
> **Como** Administração Via Media, **quero** criar, editar e arquivar planos **para** vender a plataforma em
> pacotes.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Modelo e planos iniciais no banco | — |

**Requisitos**
- Plano: nome, preço por carro ativo por mês (sem IVA), funções incluídas.
- Funções: Campanhas, Km (GPS), Categorias, No-show (confirmações), Pagamentos em lote (XML), Pagamentos pela
  Via Media, Instaladores, Licenças municipais.
- Planos iniciais: **Básico** €3 (Campanhas); **Profissional** €5 (+ Km, Categorias, No-show, Lote);
  **Completo** €8 (+ Licenças municipais, Pagamentos pela Via Media, Instaladores).
- "Pagamentos pela Via Media" no plano = pacote "com pagamentos"; sem ela = "só plataforma".
- Plano arquivado não é oferecido a novas agências; quem já o tem continua.

**❓ Pergunta ao dono — P10 (Preço):** preços e funções de cada plano. *Padrão:* os valores acima.

### US-17.02 · Mudar o plano de uma agência
> **Como** Administração Via Media, **quero** mudar o plano de uma agência **para** acompanhar a
> negociação comercial.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-17.01 |

**Requisitos**
- A mudança vale para as campanhas publicadas a partir daí; as já publicadas mantêm o preço congelado.

### US-17.03 · Funções bloqueadas pelo plano
> **Como** agência, **quero** ver claramente o que o meu plano não inclui **para** saber o que ganho ao
> mudar.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | US-17.01 |

**Critérios de aceitação**
1. Dado um plano sem "Km", então a agência não vê os km nem o mapa, e vê o aviso de que a função pertence a
   outro plano.

---

## E18 — Repasses da frota

### US-18.01 · Registar repasses aos motoristas
> **Como** gestor da frota, **quero** registar o que pago aos meus motoristas **para** controlar os
> repasses.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | 🟡 Modelo de dados feito | US-03.01, US-15.01 |

**Requisitos**
- O repasse acontece **fora da plataforma**; a área é opcional (a frota ativa se quiser).
- Para motoristas com carro próprio e independentes associados que entraram pela frota.
- Um valor por mês por campanha, igual para todos os motoristas dessa campanha.
- Meses pagos ficam **bloqueados**; mudar o valor depois não altera os meses pagos.
- Marcar vários como pagos de uma vez.

### US-18.02 · Motorista vê os seus repasses
> **Como** motorista com carro próprio, **quero** ver o que a frota me pagou **para** conferir.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-18.01 |

**Requisitos**
- Lista de repasses no app; pode reportar um problema (US-15.07).

---

## E19 — Notificações

### US-19.01 · Central de notificações
> **Como** qualquer usuário, **quero** ver as minhas notificações no sistema **para** não perder nada.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | 🟡 Modelo de dados feito | — |

**Requisitos**
- Lista com não lidas em destaque; marcar como lida; link para o item.
- Push no telemóvel para o app; e-mail para os marcos importantes.

### US-19.02 · Gatilhos automáticos
> **Como** sistema, **quero** enviar os avisos nos momentos certos **para** que cada parte aja a tempo.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-19.01 |

| Quando | Aviso | Para quem |
|---|---|---|
| Publicação | Campanha nova elegível | Frotas e independentes elegíveis |
| 72 h antes da instalação | Pedido de confirmação, com a regra de danos | Gestor da frota ou independente |
| 48 h antes, sem resposta | Vaga libertada; "Vaga aberta" a outras contas | Quem perdeu a vaga e candidatos |
| 24 h antes | Inscrições fecham; lembrete de local, data e hora | Participante, motorista, instalador; agência se faltarem carros |
| Cada instalação | Instalação concluída | Agência e marca |
| Último carro com baixa | Campanha iniciada | Agência, marca, participantes |
| Localização desligada | Os km deixaram de contar | Motorista, frota, Via Media |
| 48 h antes de cada prestação | Prepare o documento de pagamento | Frota ou independente |
| Dia da prestação | Já pode enviar o recibo | Frota ou independente |
| Recibo enviado, recusado, pago | Conferir, corrigir, recebido | As duas partes |
| 3 dias antes e no dia | Pagamento da marca à agência | Marca |
| Dia seguinte ao fim | Campanha terminada; remoção agendada | Todos |
| Fim do prazo de reclamação | Pagamento final disponível | Participante |
| Todos os carros concluídos | Relatório final disponível | Agência e marca |
| Conta aprovada ou recusada, documento recusado, alerta, bloqueio | Resultado e motivo | A pessoa ou empresa |
| 30 dias desde a última atualização | Atualizar a lista de modelos da Uber | Administração |

### US-19.03 · Preferências de notificação
> **Como** usuário, **quero** desligar avisos que não me interessam **para** receber só o importante.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-19.01 |

**Requisitos**
- Só "novas campanhas" e avisos de marketing podem ser desligados. Confirmações, pagamentos, alertas e
  bloqueios são **obrigatórios**.

---

## E20 — Backoffice da Via Media

### US-20.01 · Painel da Via Media
> **Como** Administração Via Media, **quero** ver os números do negócio **para** acompanhar a operação.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | Vários |

**Requisitos**
- Contas a validar, documentos pendentes, campanhas ativas, carros na rua, recebido, em atraso, a pagar,
  pago, problemas abertos; gráfico dos últimos 6 meses; funil de cadastros; atividade recente.

### US-20.02 · Gerir pessoas
> **Como** Administração Via Media, **quero** criar, suspender, bloquear e reativar pessoas e repor o segundo
> fator **para** administrar os acessos.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ✅ Feito (`/api/v1/admin/users`) | US-01.01 |

**Requisitos**
- Listar com filtros (conta, estado, nível de acesso, nome ou e-mail) e paginação.
- Criar pessoa com link de ativação; suspender e bloquear com motivo; reativar; repor o segundo fator;
  reenviar o e-mail de ativação.
- Ninguém altera o estado da própria conta.
- Operações consulta; só a Administração altera.

### US-20.03 · Equipa e cargos
> **Como** Administração Via Media, **quero** gerir a equipa e as permissões por área **para** dar a cada
> pessoa só o acesso de que precisa.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | 🟡 Modelo de cargos no banco | US-20.02 |

**Requisitos**
- Cada área do backoffice tem 3 níveis: sem acesso, consultar, gerir.
- Cargos de base (ajustáveis, não apagáveis): Administração (tudo); Operações (gere contas, documentos e
  problemas; consulta o resto, sem pagamentos); Financeiro (gere pagamentos e planos; consulta o resto, sem
  validação de contas).
- Novos cargos e ajuste de permissões para uma pessoa só.

### US-20.04 · Veículos e campanhas
> **Como** Operações Via Media, **quero** consultar todos os carros e campanhas **para** dar suporte.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | ⬜ | E04, E07 |

**Requisitos**
- Carros: conta, motorista, documentos, campanha atual. Campanhas: valores, estado, vagas, problemas.

### US-20.05 · Histórico de alterações (auditoria)
> **Como** Administração Via Media, **quero** consultar quem alterou o quê e quando **para** investigar
> problemas e provar o que aconteceu.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | 🟡 Registo automático feito; falta a consulta | — |

**Requisitos**
- Pesquisa por tabela, registo, pessoa, pedido e período; mostra antes e depois de cada alteração.
- O histórico não pode ser alterado nem apagado.

---

## E21 — Alertas, bloqueios, recursos e reputação

### US-21.01 · Enviar alerta
> **Como** Operações Via Media, **quero** enviar um alerta a quem não cumpriu **para** dar a chance de
> corrigir antes de penalizar.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | 🟡 Modelo de dados feito | US-20.02 |

**Requisitos**
- Motivo, mensagem e **prazo para corrigir**; regista quando a pessoa abriu o alerta (prova de que viu).
- Um alerta novo substitui o anterior.
- Modelos de texto editáveis com `{nome}`, `{conta}`, `{motivo}` e `{prazo}`.

### US-21.02 · Suspender e bloquear
> **Como** Operações Via Media, **quero** suspender ou bloquear contas que não cumprem **para** proteger as
> campanhas.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ✅ Feito para pessoas; falta para a conta (empresa) | US-20.02 |

**Requisitos**
- **Suspensa:** não entra. **Bloqueada:** entra só para ver o histórico, os pagamentos pendentes e recorrer.
- Sessões terminadas na hora.
- Carros em campanha de uma conta bloqueada: a Via Media decide se ficam até o fim ou saem.

**❓ Pergunta ao dono — P11 (Penalidades):** que faltas levam a alerta, suspensão ou bloqueio? Há multa? A
decisão é automática ou sempre de uma pessoa? *Padrão:* sempre decidida por uma pessoa da Via Media, sem
multa.

### US-21.03 · Recorrer
> **Como** pessoa alertada ou bloqueada, **quero** responder com a minha justificação e provas **para** pedir
> a revisão.

| Prioridade | Estado | Depende de |
|---|---|---|
| P2 | 🟡 Modelo de dados feito | US-21.01 |

**Requisitos**
- Texto e anexos; a Via Media aceita (o alerta sai ou a conta é desbloqueada) ou recusa com resposta.
- Motivos de força maior (doença, acidente) analisados com os comprovativos.

### US-21.04 · Reputação
> **Como** sistema, **quero** manter uma reputação de 0 a 100 por conta **para** dar prioridade aos
> participantes que cumprem.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | 🟡 Modelo de dados feito | E09, E10, E12 |

**Requisitos (padrão)**
- Começa em 50; +1 por campanha concluída sem reclamação; −10 por no-show; −5 por desistência antes da
  instalação; −15 por desistência durante a campanha.
- Usada para ordenar os avisos de campanhas novas (US-07.04).
- O participante vê a própria reputação; a agência não vê.

**❓ Pergunta ao dono — P5 (Aceite e vagas):** quem tem melhor histórico tem prioridade nas vagas?
*Padrão:* não; a reputação só ordena os avisos.

---

## E22 — Privacidade e dados pessoais

### US-22.01 · Termos e política de privacidade
> **Como** usuário, **quero** ler e aceitar os termos de uso e a política de privacidade **para** saber como os
> meus dados são tratados.

| Prioridade | Estado | Depende de |
|---|---|---|
| P1 | ⬜ | US-02.01 |

**Requisitos**
- Aceite no cadastro, com versão, data e hora; nova versão pede novo aceite no próximo login.
- Os textos são fornecidos pela Via Media (jurista).

### US-22.02 · Exportar os meus dados
> **Como** usuário, **quero** descarregar os meus dados pessoais **para** exercer o meu direito de acesso
> (RGPD).

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | — |

**Requisitos**
- Pedido no perfil; arquivo gerado com perfil, veículos, campanhas, pagamentos e consentimentos.

### US-22.03 · Encerrar a conta
> **Como** usuário, **quero** pedir o encerramento da conta **para** deixar de usar a plataforma.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | — |

**Requisitos**
- Não é possível com campanhas em curso ou pagamentos pendentes.
- Os dados pessoais são apagados ou anonimizados; os dados fiscais ficam guardados pelo prazo legal
  (10 anos).

### US-22.04 · Limpeza automática de dados
> **Como** Via Media, **quero** apagar dados que já não são necessários **para** cumprir o RGPD.

| Prioridade | Estado | Depende de |
|---|---|---|
| P3 | ⬜ | US-11.02 |

**Requisitos (padrão)**
- Pontos de GPS detalhados: 90 dias após o fim da campanha (os km agregados ficam).
- Fotos da instalação e da remoção: 1 ano após o fim da campanha (as de danos registados e as de pagamento ficam).
- Documentos de identificação (Cartão de Cidadão e documento do gerente): 1 ano após o encerramento da conta. Nas
  contas ativas ficam, porque são o que validou a conta (decisão de 10/12/2026).
- Ficam sempre: o certificado de matrícula (é do carro), a certidão permanente (é da empresa) e os dados fiscais
  (10 anos).

---

## Perguntas ao dono e histórias afetadas

| Pergunta | Tema | Histórias que dependem dela |
|---|---|---|
| P1 ⚖️ | Legalidade (TVDE com publicidade; licença para movimentar dinheiro de terceiros) | US-02.02, US-15.04 |
| P2 ⚖️ | Fiscal (rendimento, IRS, em nome de quem é o recibo) | US-15.01 a US-15.05 |
| P3 | Quem pode participar (só TVDE, idade, zona habitual, documentos) | US-02.02, US-04.01, US-05.01 |
| P4 | Campanhas (aprovação, valor único, ganho da Via Media, alterar, cancelar) | US-07.01, US-07.03, US-07.05, US-07.06 |
| P5 | Aceite e vagas (assinatura, prioridade, aceite do motorista) | US-08.02, US-21.04 |
| P6 | Confirmações (janela e substitutos) | US-09.01, US-09.02 |
| P7 | Instalação e danos (fotos, instalador, danos na pintura) | US-10.02, US-10.06, US-12.03 |
| P8 | Localização e o que a marca vê | US-11.01, US-11.02, US-13.01 |
| P9 | Pagamentos (quando pedir, fotos, só após receber, proporcional) | US-11.05, US-15.02, US-15.04 |
| P10 | Preço dos planos | US-16.03, US-17.01 |
| P11 | Penalidades | US-08.04, US-10.05, US-11.05, US-21.02 |

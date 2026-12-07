# Via Media — Perguntas de Negócio para o Dono do Sistema

> Decisões de negócio que definem como o sistema funciona. Cada uma tem o **padrão**: o que será feito
> se não houver resposta. ⚖️ = precisa também de jurista ou contabilista. Abreviações: h = horas; km = quilómetros; € = euros.

---

**1. ⚖️ Legalidade do modelo**
- Carros **TVDE** (Transporte em Veículo Descaracterizado a partir de plataforma Eletrónica: carros de motoristas de aplicativo como Uber e Bolt) podem levar publicidade exterior?
- A agência paga à Via Media e a Via Media paga os participantes. Receber e repassar dinheiro de
  terceiros pode exigir licença do Banco de Portugal (banco central português, que autoriza as empresas que movimentam dinheiro de outras pessoas). Já há parecer?

Padrão: o módulo de pagamentos espera pelo parecer.
Resposta:

**2. ⚖️ Fiscal**
- O motorista presta **serviço de publicidade** ou **cede espaço no carro**?
- Quem paga tem de **reter IRS** (Imposto sobre o Rendimento das Pessoas Singulares: o imposto de renda de pessoa física em Portugal) do motorista, ou seja, descontar parte do valor e entregar ao Estado?
- O recibo verde (documento fiscal do trabalhador autónomo, emitido no Portal das Finanças) ou a fatura-recibo (nota fiscal de empresa, usada pelas frotas) é emitido em nome da **Via Media** ou da **agência**?

Padrão: emitido em nome de quem paga; sem retenção de IRS.
Resposta:

**3. Quem pode participar**
- Só carros **TVDE**, ou qualquer carro particular?
- Idade máxima do carro: 8 anos (6 no Black, a categoria de luxo da Uber)?
- A "zona habitual de circulação" é informada pelo motorista e conta para escolher as campanhas, ou basta
  o distrito e o concelho do carro?
- Além do certificado de matrícula (documento do carro), do Cartão de Cidadão (documento de identidade português) e do comprovativo de IBAN (International Bank Account Number: número da conta bancária, no formato `PT50 …`), exige **seguro**,
  **inspeção periódica** e **licença TVDE** (autorização do motorista para trabalhar em aplicativos)?

Padrão: só TVDE; 8 anos; distrito e concelho; sem seguro, inspeção nem licença TVDE.
Resposta:

**4. Campanhas**
- A Via Media **aprova** a campanha antes de ela ser publicada?
- O valor por carro é **único** por campanha, ou pode variar por zona e categoria?
- A Via Media ganha **só com o plano** (valor por carro por mês), sem porcentagem sobre a campanha?
- Depois de publicada, a campanha pode ser **alterada** (todos aceitam de novo)? **Cancelar** tem multa
  para a agência ou compensação para os participantes?

Padrão: sem aprovação; valor único; ganho só pelo plano; sem alteração; cancelamento sem multa até a
instalação.
Resposta:

**5. Aceite e vagas**
- A aceitação das condições pode ser um **clique registrado**, ou precisa de **assinatura com Chave Móvel
  Digital** (assinatura digital oficial do governo português, feita pelo telemóvel) **ou Cartão de Cidadão**?
- As vagas vão para **quem chega primeiro**, ou quem tem melhor histórico tem prioridade?
- O motorista da frota também precisa aceitar a campanha, ou só o gestor?

Padrão: clique registrado; primeiro a chegar; só o gestor.
Resposta:

**6. Confirmações antes da instalação**
O Fluxo (documento `Fluxo_App` com o pedido do cliente) pede confirmação **48 h** e **24 h** antes; o protótipo (versão de demonstração já feita) usa **72 h** (pedido), **48 h** (sem
resposta, perde a vaga) e **24 h** (lembrete final). Qual fica? A vaga perdida vai para qualquer
participante, ou a mesma frota tem prioridade para substituir o carro?

Padrão: 72 h / 48 h / 24 h; a vaga vai para qualquer participante.
Resposta:

**7. Instalação e danos**
- Quem tira as fotos **antes** da instalação: o **motorista** (e alguém aprova antes de o instalador ser
  autorizado, como diz o Fluxo) ou o **instalador** no local?
- Quem contrata e **paga o instalador**: a agência ou a Via Media?
- Quem responde por **danos na pintura** causados pelo vinil ou pela remoção, e em quanto tempo o
  motorista pode reclamar?

Padrão: o instalador tira as fotos; a agência contrata e paga o instalador e responde pelos danos.
Resposta:

**8. Localização e o que a marca vê**
- O motorista é **obrigado** a partilhar a localização durante toda a campanha? O pagamento **depende**
  dos quilómetros, ou eles servem só para o relatório?
- A marca vê a **matrícula e o trajeto** de cada carro, ou só os km e os concelhos percorridos?

Padrão: partilha obrigatória; o pagamento não depende dos km; a marca vê a matrícula, os km e o mapa
com atraso e sem identificar o motorista.
Resposta:

**9. Pagamentos aos participantes**
- O participante pede o pagamento a **cada 30 dias** (Fluxo) ou em **datas fixas** de cada campanha
  (protótipo)?
- Para pedir, precisa enviar **fotos atuais** do carro?
- A Via Media **só paga depois de receber** da agência, mesmo que a agência atrase?
- Quem entra ou sai a meio do mês recebe **proporcional** aos dias?

Padrão: datas fixas; com fotos atuais; só paga depois de receber; sem proporcional.
Resposta:

**10. Preço para as agências**
Quanto custam os planos (hoje: €3 / €5 / €8 por carro por mês) e o que cada um inclui? Há mensalidade
mínima ou taxa de adesão?

Padrão: €3 / €5 / €8, sem mínimo nem adesão.
Resposta:

**11. Penalidades**
O que acontece quando o carro **não aparece** na instalação ou o participante **desiste** (antes e durante
a campanha)? Quantas faltas levam a aviso, suspensão ou bloqueio? Há multa? A decisão é automática ou
sempre de uma pessoa da Via Media?

Padrão: só piora o histórico; aviso, suspensão e bloqueio decididos pela Via Media.
Resposta:

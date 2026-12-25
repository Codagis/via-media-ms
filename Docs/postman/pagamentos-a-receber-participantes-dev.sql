-- Só para desenvolvimento: prepara dados para testar a collection "via-media-pagamentos-a-receber-participantes".
-- Ainda não há o fluxo da instalação (T-07.02) nem a aprovação do IBAN pela Via Media (T-08.02) para chegar a um carro
-- instalado com IBAN validado. Este script faz esses passos à mão para a conta (frota ou independente) da pessoa com o
-- e-mail indicado abaixo, que já tem de ter uma participação numa campanha (por exemplo, reservada no catálogo).
-- Troque 'pessoa@exemplo.pt' pelo e-mail da pessoa que vai pedir o token. Atenção: o passo 2 muda o plano de pagamento
-- dessa campanha para único, a vencer ontem; use uma campanha de teste.

-- 1. Carro instalado e a rodar.
update campaign_vehicle cvh
set status = 'ACTIVE', status_changed_at = now(), installed_at = coalesce(cvh.installed_at, now())
where cvh.organization_id = (select usr.organization_id from "user" usr where usr.email = 'pessoa@exemplo.pt')
  and cvh.status in ('RESERVED', 'AWAITING_CONFIRMATION', 'CONFIRMED', 'FINAL_CONFIRMED', 'INSTALLED');

-- 2. Campanha ativa, com pagamento único já vencido (ontem), para a prestação poder ser pedida hoje.
update campaign cmp
set status = 'ACTIVE', payment_plan_kind = 'SINGLE', payment_day = null, payment_date = current_date - 1
where cmp.id in (select cvh.campaign_id
                 from campaign_vehicle cvh
                 where cvh.organization_id = (select usr.organization_id from "user" usr where usr.email = 'pessoa@exemplo.pt')
                   and cvh.status = 'ACTIVE');

-- 3. IBAN validado (só se a conta ainda não tiver um).
update organization org
set iban = 'PT50000201231234567890154'
where org.id = (select usr.organization_id from "user" usr where usr.email = 'pessoa@exemplo.pt')
  and org.iban is null;

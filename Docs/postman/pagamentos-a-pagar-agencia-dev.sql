-- Só para desenvolvimento: prepara dados para testar a collection "via-media-pagamentos-a-pagar-agencia".
-- Antes, corra pagamentos-a-receber-participantes-dev.sql para um participante com carro numa campanha desta agência
-- (a campanha fica ACTIVE e o carro ACTIVE). Troque 'agencia@exemplo.pt' pelo e-mail do administrador da agência.
-- As prestações à Via Media e as faturas do plano nascem no job diário (ver a descrição da collection).

-- 1. Plano Profissional (tem os "Pagamentos em lote") e IBAN da agência (só se ainda não tiver um).
update organization org
set plan_id = '01930000-0000-7000-8000-000000000102',
    iban = coalesce(org.iban, 'PT50000201231234567890154')
where org.id = (select usr.organization_id from "user" usr where usr.email = 'agencia@exemplo.pt');

-- 2. Plano congelado nas campanhas ativas da agência publicadas antes de haver essa fotografia.
update campaign cmp
set plan_name = coalesce(cmp.plan_name, 'Profissional'),
    plan_fee_per_vehicle = coalesce(cmp.plan_fee_per_vehicle, 5.00)
where cmp.agency_org_id = (select usr.organization_id from "user" usr where usr.email = 'agencia@exemplo.pt')
  and cmp.status in ('ACTIVE', 'REMOVING', 'COMPLETED');

-- 3. (Opcional) Pacote "só plataforma": a agência paga diretamente aos participantes desta campanha. Troque o título.
-- Faça-o antes de o participante pedir o pagamento e antes de o job criar as prestações à Via Media.
update campaign cmp
set payment_by = 'AGENCY'
where cmp.agency_org_id = (select usr.organization_id from "user" usr where usr.email = 'agencia@exemplo.pt')
  and cmp.title = 'Título da campanha de teste'
  and not exists (select 1 from receivable rcv where rcv.campaign_id = cmp.id and rcv.leg = 'AGENCY_TO_PLATFORM');

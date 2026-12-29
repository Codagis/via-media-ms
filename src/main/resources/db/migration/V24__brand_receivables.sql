-- -----------------------------------------------------------------------------------------------------
-- Pagamentos a receber da marca (T-02.09): cada campanha publicada por uma agência para uma marca cliente tem um
-- pagamento da marca à agência, com o valor por indicar (0) e a data da instalação até a agência os combinar.
-- Cria esse pagamento nas campanhas já publicadas antes desta versão.
-- -----------------------------------------------------------------------------------------------------
insert into receivable (id, campaign_id, leg, installment, from_org_id, to_org_id, to_iban, amount, due_on)
select gen_random_uuid(), cmp.id, 'BRAND_TO_AGENCY', null, cmp.advertiser_org_id, cmp.agency_org_id, org.iban, 0, cmp.installation_date
from campaign cmp
inner join organization org on org.id = cmp.agency_org_id
where cmp.status not in ('DRAFT', 'CANCELLED')
  and cmp.advertiser_org_id is not null
  and not org.direct_brand
  and not exists (select 1 from receivable rcv where rcv.campaign_id = cmp.id and rcv.leg = 'BRAND_TO_AGENCY');

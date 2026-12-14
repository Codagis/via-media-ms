-- Só para desenvolvimento: cria um pagamento já pago (prestação 1, 123,00 € com IVA) da agência à frota, para testar
-- a collection "via-media-problemas-pagamentos". Os pagamentos ainda não têm ecrãs que os criem pela API.
-- Troque os e-mails pelo do gestor de frota (quem recebe e reporta) e pelo do administrador da agência (quem paga).
-- No fim mostra o id do pagamento: copie-o para a variável "targetId" da collection.

with fro as (
    select usr.organization_id id from "user" usr where lower(usr.email) = lower('frota@exemplo.pt')
),
age as (
    select usr.organization_id id from "user" usr where lower(usr.email) = lower('agencia@exemplo.pt')
),
cmp as (
    insert into campaign (id, agency_org_id, advertiser_name, title, monthly_amount, amount_per_vehicle, payment_plan_kind, payment_by,
                          payment_date, starts_on, ends_on, vehicles_required, vinyl_size, damage_policy, installation_date,
                          installation_time, installation_location, status)
    select gen_random_uuid(), age.id, 'Marca de teste', 'Campanha de teste (problemas)', 100, 100, 'SINGLE', 'AGENCY',
           current_date, current_date - 30, current_date + 30, 1, 'SMALL', 'DO_NOT_APPLY', current_date - 30, '10:00', 'Lisboa', 'ACTIVE'
    from age
    returning id, agency_org_id
)
insert into payout_request (id, beneficiary_org_id, campaign_id, installment, period_from, period_to, due_on, amount, vat_rate,
                            vat_amount, status, paid_by, payer_org_id, paid_at)
select gen_random_uuid(), fro.id, cmp.id, 1, current_date - 30, current_date, current_date, 100, 0.23, 23, 'PAID', 'AGENCY',
       cmp.agency_org_id, now()
from fro, cmp
returning id as "targetId";

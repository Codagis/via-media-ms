-- Só para desenvolvimento: prepara os dados para testar a collection "via-media-relatorio-final".
-- A reserva de carros (T-04.02), a instalação (T-07.x) e o GPS ainda não criam dados reais, por isso este script cria
-- diretamente duas campanhas "[Postman] Relatório": uma concluída (relatório disponível) e uma em remoção (relatório
-- recusado com 422). Pode correr-se de novo: apaga e recria só o que é "[Postman] Relatório" e os carros PM-1x-AA.
-- Troque 'gestor@exemplo.pt' pelo e-mail da pessoa da agência (AGENCY_ADMIN ou AGENCY_USER) e, para testar a versão da
-- marca, 'marca@exemplo.pt' pelo e-mail de um ADVERTISER_USER (passo 5).
-- Quilómetros e concelhos: só aparecem com a função Quilómetros no plano da agência. Para os ver, descomente o passo 0.

-- 0. (Opcional) Plano Profissional na agência.
-- update organization set plan_id = '01930000-0000-7000-8000-000000000102'
-- where id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'));

-- 1. Contas participantes (se ainda não existirem).
insert into organization (id, type, name, nif, email, approval)
select gen_random_uuid(), prt.tipo, prt.nome, prt.nif, prt.email, 'APPROVED'
from (values ('FLEET', 'Frota Postman', '500000042', 'frota.postman@exemplo.pt'),
             ('INDEPENDENT', 'Independente Postman', '200000012', 'independente.postman@exemplo.pt')) prt (tipo, nome, nif, email)
where not exists (select 1 from organization org where org.type = prt.tipo and org.nif = prt.nif);

-- 2. Apagar os dados de uma corrida anterior.
delete
from campaign cmp
where cmp.title like '[Postman] Relatório%'
  and cmp.agency_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'));

delete from vehicle vcl where vcl.plate in ('PM-11-AA', 'PM-12-AA', 'PM-13-AA', 'PM-14-AA');

-- 3. Carros das contas participantes.
insert into vehicle (id, owner_org_id, plate, brand, model, manufacture_year, body_type, district, municipality, status)
select gen_random_uuid(), org.id, vcl.matricula, 'Toyota', 'Corolla', 2022, 'SEDAN', 'Lisboa', 'Lisboa', 'ACTIVE'
from (values ('PM-11-AA', '500000042'), ('PM-12-AA', '200000012'), ('PM-13-AA', '500000042'),
             ('PM-14-AA', '200000012')) vcl (matricula, nif)
inner join organization org on org.nif = vcl.nif and org.type in ('FLEET', 'INDEPENDENT');

-- 4. Duas campanhas: uma concluída e uma em remoção (com um carro ainda REMOVED).
insert into campaign (id, agency_org_id, advertiser_name, title, monthly_amount, amount_per_vehicle, payment_plan_kind,
                      payment_date, payment_by, starts_on, ends_on, vehicles_required, vehicles_confirmed, vinyl_size,
                      damage_policy, installation_date, installation_time, installation_location, status, published_at,
                      completed_at, plan_name, plan_fee_per_vehicle)
select gen_random_uuid(), usr.organization_id, 'Marca Postman', cmp.titulo, 100, 200, 'SINGLE', cmp.inicio, 'VIA_MEDIA',
       cmp.inicio, cmp.inicio + 59, 3, 0, 'MEDIUM', 'DO_NOT_APPLY', cmp.inicio, '10:00', 'Oficina Central, Lisboa',
       cmp.estado, now() - interval '90 days', cmp.concluida, 'Profissional', 5
from "user" usr
cross join (values ('[Postman] Relatório concluída', 'COMPLETED', current_date - 75, now() - interval '5 days'),
                   ('[Postman] Relatório em remoção', 'REMOVING', current_date - 61, null::timestamptz))
    cmp (titulo, estado, inicio, concluida)
where lower(usr.email) = lower('gestor@exemplo.pt');

insert into campaign_zone (id, campaign_id, scope, vehicles, excluded_municipalities)
select gen_random_uuid(), cmp.id, 'NATIONAL', 3, '{}'
from campaign cmp
where cmp.title like '[Postman] Relatório%'
  and cmp.agency_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'));

insert into offer (id, campaign_id, organization_id, vehicles_offered, status)
select gen_random_uuid(), cmp.id, org.id, 2, 'VEHICLES_ASSIGNED'
from campaign cmp
cross join organization org
where cmp.title like '[Postman] Relatório%'
  and cmp.agency_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'))
  and org.nif in ('500000042', '200000012')
  and org.type in ('FLEET', 'INDEPENDENT');

-- 5. (Opcional) Ligar as campanhas à marca, para testar a versão da marca com um ADVERTISER_USER.
-- update campaign set advertiser_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('marca@exemplo.pt'))
-- where title like '[Postman] Relatório%'
--   and agency_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'));

-- 6. Carros: concluída com PM-11 e PM-12 concluídos e PM-13 que faltou; em remoção com PM-14 ainda REMOVED.
insert into campaign_vehicle (id, campaign_id, offer_id, organization_id, vehicle_id, plate, vehicle_label, category, zone_id,
                              status, status_changed_at, damage_policy, slot_date, slot_time, slot_location, booked_from,
                              booked_to, installed_at, removed_at, km_total)
select gen_random_uuid(), cmp.id, ofr.id, vcl.owner_org_id, vcl.id, vcl.plate, 'Toyota Corolla', 'STANDARD', czn.id,
       crr.estado, now(), 'DO_NOT_APPLY', cmp.installation_date, '10:00', 'Oficina Central, Lisboa', cmp.starts_on,
       cmp.ends_on, crr.instalado, crr.removido, crr.km
from (values ('[Postman] Relatório concluída', 'PM-11-AA', 'COMPLETED', now() - interval '75 days', now() - interval '15 days', 1250.40),
             ('[Postman] Relatório concluída', 'PM-12-AA', 'COMPLETED', now() - interval '75 days', now() - interval '15 days', 980.10),
             ('[Postman] Relatório concluída', 'PM-13-AA', 'NO_SHOW', null::timestamptz, null::timestamptz, 0),
             ('[Postman] Relatório em remoção', 'PM-14-AA', 'REMOVED', now() - interval '61 days', now() - interval '1 day', 700.00))
    crr (titulo, matricula, estado, instalado, removido, km)
inner join campaign cmp on cmp.title = crr.titulo
inner join vehicle vcl on vcl.plate = crr.matricula
inner join offer ofr on ofr.campaign_id = cmp.id and ofr.organization_id = vcl.owner_org_id
inner join campaign_zone czn on czn.campaign_id = cmp.id
where cmp.agency_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'));

-- 7. Quilómetros por concelho e um incidente resolvido.
insert into campaign_vehicle_km_municipality (id, campaign_vehicle_id, municipality, km)
select gen_random_uuid(), cvh.id, kmm.concelho, kmm.km
from (values ('PM-11-AA', 'Lisboa', 900.40), ('PM-11-AA', 'Oeiras', 350.00), ('PM-12-AA', 'Lisboa', 600.10),
             ('PM-12-AA', 'Amadora', 380.00)) kmm (matricula, concelho, km)
inner join campaign_vehicle cvh on cvh.plate = kmm.matricula;

insert into incident (id, campaign_vehicle_id, reporter_id, type, description, status, resolved_at, created_at)
select gen_random_uuid(), cvh.id, usr.id, 'VINYL_DAMAGE', 'Vinil levantado na porta traseira.', 'RESOLVED', now() - interval '20 days',
       now() - interval '30 days'
from campaign_vehicle cvh
cross join "user" usr
where cvh.plate = 'PM-12-AA'
  and lower(usr.email) = lower('gestor@exemplo.pt');

-- 8. Conferir: tem de mostrar 4 carros nas duas campanhas.
select cmp.title, cmp.status, cvh.plate, cvh.status, cvh.km_total
from campaign_vehicle cvh
inner join campaign cmp on cmp.id = cvh.campaign_id
where cmp.title like '[Postman] Relatório%'
order by cmp.title, cvh.plate;

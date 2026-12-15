-- Só para desenvolvimento: prepara os dados para testar a collection "via-media-painel-da-campanha".
-- A reserva de carros (T-04.02) ainda não existe na API, por isso este script cria diretamente duas campanhas
-- "[Postman] Painel" com carros, quilómetros, GPS e um incidente. Pode correr-se de novo: apaga e recria só o que é
-- "[Postman] Painel" e os carros PM-0x-AA. Troque o e-mail abaixo pelo da pessoa da agência com que vai entrar
-- (AGENCY_ADMIN ou AGENCY_USER).
-- Quilómetros e mapa: só aparecem com a função Quilómetros no plano da agência (Profissional ou Completo). Para os ver,
-- descomente o passo 0.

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
where cmp.title like '[Postman] Painel%'
  and cmp.agency_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'));

delete from vehicle vcl where vcl.plate in ('PM-01-AA', 'PM-02-AA', 'PM-03-AA', 'PM-04-AA', 'PM-05-AA');

-- 3. Carros das contas participantes.
insert into vehicle (id, owner_org_id, plate, brand, model, manufacture_year, body_type, district, municipality, status)
select gen_random_uuid(), org.id, vcl.matricula, 'Toyota', 'Corolla', 2022, 'SEDAN', 'Lisboa', 'Lisboa', 'ACTIVE'
from (values ('PM-01-AA', '500000042'), ('PM-02-AA', '500000042'), ('PM-03-AA', '200000012'),
             ('PM-04-AA', '500000042'), ('PM-05-AA', '200000012')) vcl (matricula, nif)
inner join organization org on org.nif = vcl.nif and org.type in ('FLEET', 'INDEPENDENT');

-- 4. Duas campanhas: uma ativa (painel completo) e uma aberta (retirar carro e cancelar).
insert into campaign (id, agency_org_id, advertiser_name, title, monthly_amount, amount_per_vehicle, payment_plan_kind,
                      payment_date, payment_by, starts_on, ends_on, vehicles_required, vehicles_confirmed, vinyl_size,
                      damage_policy, installation_date, installation_time, installation_location, status, published_at,
                      plan_name, plan_fee_per_vehicle)
select gen_random_uuid(), usr.organization_id, 'Marca Postman', cmp.titulo, 100, 200, 'SINGLE', cmp.inicio, 'VIA_MEDIA',
       cmp.inicio, cmp.inicio + 60, 3, cmp.reservadas, 'MEDIUM', 'DO_NOT_APPLY', cmp.inicio, '10:00',
       'Oficina Central, Lisboa', cmp.estado, now(), 'Profissional', 5
from "user" usr
cross join (values ('[Postman] Painel ativo', 'ACTIVE', current_date - 10, 2),
                   ('[Postman] Painel a cancelar', 'OPEN', current_date + 20, 2)) cmp (titulo, estado, inicio, reservadas)
where lower(usr.email) = lower('gestor@exemplo.pt');

insert into campaign_zone (id, campaign_id, scope, vehicles, excluded_municipalities)
select gen_random_uuid(), cmp.id, 'NATIONAL', 3, '{}'
from campaign cmp
where cmp.title like '[Postman] Painel%'
  and cmp.agency_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'));

insert into offer (id, campaign_id, organization_id, vehicles_offered, status)
select gen_random_uuid(), cmp.id, org.id, 2, 'VEHICLES_ASSIGNED'
from campaign cmp
cross join organization org
where cmp.title like '[Postman] Painel%'
  and cmp.agency_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'))
  and org.nif in ('500000042', '200000012')
  and org.type in ('FLEET', 'INDEPENDENT');

-- 5. Carros nas campanhas: ativa com PM-01 e PM-03 na rua e PM-02 libertado; aberta com PM-04 reservado e PM-05 sem
--    resposta à confirmação.
insert into campaign_vehicle (id, campaign_id, offer_id, organization_id, vehicle_id, plate, vehicle_label, category, zone_id,
                              status, status_changed_at, damage_policy, slot_date, slot_time, slot_location, booked_from,
                              booked_to, installed_at, km_total, confirmation_requested_at)
select gen_random_uuid(), cmp.id, ofr.id, vcl.owner_org_id, vcl.id, vcl.plate, 'Toyota Corolla', 'STANDARD', czn.id,
       crr.estado, now(), 'DO_NOT_APPLY', cmp.installation_date, '10:00', 'Oficina Central, Lisboa', cmp.starts_on,
       cmp.ends_on, crr.instalado, crr.km, crr.pedido
from (values ('[Postman] Painel ativo', 'PM-01-AA', 'ACTIVE', now() - interval '10 days', 120.50, null::timestamptz),
             ('[Postman] Painel ativo', 'PM-03-AA', 'ACTIVE', now() - interval '10 days', 80.00, null::timestamptz),
             ('[Postman] Painel ativo', 'PM-02-AA', 'RELEASED', null, 0, null::timestamptz),
             ('[Postman] Painel a cancelar', 'PM-04-AA', 'RESERVED', null, 0, null::timestamptz),
             ('[Postman] Painel a cancelar', 'PM-05-AA', 'AWAITING_CONFIRMATION', null, 0, now() - interval '2 days'))
    crr (titulo, matricula, estado, instalado, km, pedido)
inner join campaign cmp on cmp.title = crr.titulo
inner join vehicle vcl on vcl.plate = crr.matricula
inner join offer ofr on ofr.campaign_id = cmp.id and ofr.organization_id = vcl.owner_org_id
inner join campaign_zone czn on czn.campaign_id = cmp.id
where cmp.agency_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'));

-- 6. Quilómetros por dia, posições GPS (a de há 2 horas aparece no mapa; a de há 10 minutos ainda não) e um incidente.
insert into campaign_vehicle_km_daily (id, campaign_vehicle_id, day, km)
select gen_random_uuid(), cvh.id, current_date - dia.atras, round(cvh.km_total / 2, 2)
from campaign_vehicle cvh
cross join (values (1), (2)) dia (atras)
where cvh.plate in ('PM-01-AA', 'PM-03-AA');

insert into gps_point (campaign_vehicle_id, user_id, recorded_at, latitude, longitude, accuracy_m, accepted)
select cvh.id, usr.id, now() - pos.atraso, pos.lat, pos.lng, 5, true
from campaign_vehicle cvh
cross join "user" usr
cross join (values (interval '2 hours', 38.7223, -9.1393), (interval '10 minutes', 38.7500, -9.1500)) pos (atraso, lat, lng)
where cvh.plate in ('PM-01-AA', 'PM-03-AA')
  and lower(usr.email) = lower('gestor@exemplo.pt');

insert into incident (id, campaign_vehicle_id, reporter_id, type, description, status)
select gen_random_uuid(), cvh.id, usr.id, 'VINYL_DAMAGE', 'Vinil levantado na porta traseira.', 'OPEN'
from campaign_vehicle cvh
cross join "user" usr
where cvh.plate = 'PM-03-AA'
  and lower(usr.email) = lower('gestor@exemplo.pt');

-- 7. Conferir: tem de mostrar 5 carros nas duas campanhas.
select cmp.title, cmp.status, cvh.plate, cvh.status, cvh.km_total
from campaign_vehicle cvh
inner join campaign cmp on cmp.id = cvh.campaign_id
where cmp.title like '[Postman] Painel%'
order by cmp.title, cvh.plate;

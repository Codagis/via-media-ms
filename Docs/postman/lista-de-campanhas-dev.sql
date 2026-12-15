-- Só para desenvolvimento: prepara os dados para testar a collection "via-media-lista-de-campanhas".
-- Cria duas marcas clientes e cinco campanhas "[Postman]" em estados, datas e marcas diferentes, para cada filtro da
-- lista ter um resultado conhecido. Pode correr-se de novo: apaga e recria só as campanhas "[Postman]" da agência.
-- Troque o e-mail abaixo pelo da pessoa da agência com que vai entrar (AGENCY_ADMIN ou AGENCY_USER).

-- 1. Marcas clientes da agência (se ainda não existirem).
insert into organization (id, type, name, nif, email, approval, agency_org_id)
select gen_random_uuid(), 'ADVERTISER', mrc.nome, mrc.nif, mrc.email, 'APPROVED', usr.organization_id
from "user" usr
cross join (values ('Marca Postman A', '500000018', 'marca.postman.a@exemplo.pt'),
                   ('Marca Postman B', '500000026', 'marca.postman.b@exemplo.pt')) mrc (nome, nif, email)
where lower(usr.email) = lower('gestor@exemplo.pt')
  and not exists (select 1
                  from organization org
                  where org.type = 'ADVERTISER'
                    and org.agency_org_id = usr.organization_id
                    and org.nif = mrc.nif);

-- 2. Apagar as campanhas "[Postman]" de uma corrida anterior.
delete
from campaign cmp
where cmp.title like '[Postman]%'
  and cmp.agency_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'));

-- 3. Cinco campanhas, da mais antiga (Rascunho) para a mais recente (Cancelada).
insert into campaign (id, agency_org_id, advertiser_org_id, advertiser_name, title, monthly_amount, amount_per_vehicle,
                      payment_plan_kind, payment_date, payment_by, starts_on, ends_on, vehicles_required,
                      vehicles_confirmed, vinyl_size, damage_policy, installation_date, installation_time,
                      installation_location, status, published_at, created_at)
select gen_random_uuid(), usr.organization_id, org.id, org.name, cmp.titulo, 100, 300, 'SINGLE', cmp.inicio, 'VIA_MEDIA',
       cmp.inicio, cmp.fim, cmp.vagas, cmp.reservadas, 'MEDIUM', 'DO_NOT_APPLY', cmp.inicio, '10:00', 'Oficina Central, Lisboa',
       cmp.estado, case when cmp.estado <> 'DRAFT' then now() - cmp.antiguidade end, now() - cmp.antiguidade
from "user" usr
cross join (values ('[Postman] Rascunho 50% off', 'Marca Postman A', 'DRAFT',     date '2027-02-01', date '2027-03-02', 10, 0,  interval '50 minutes'),
                   ('[Postman] Primavera',        'Marca Postman A', 'OPEN',      date '2027-04-01', date '2027-06-29', 30, 12, interval '40 minutes'),
                   ('[Postman] Verão',            'Marca Postman B', 'FILLED',    date '2027-07-01', date '2027-08-30', 20, 20, interval '30 minutes'),
                   ('[Postman] Outono',           'Marca Postman B', 'ACTIVE',    date '2027-10-01', date '2027-12-29', 15, 15, interval '20 minutes'),
                   ('[Postman] Cancelada',        'Marca Postman A', 'CANCELLED', date '2027-03-01', date '2027-03-31', 5,  0,  interval '10 minutes'))
    cmp (titulo, marca, estado, inicio, fim, vagas, reservadas, antiguidade)
inner join organization org on org.type = 'ADVERTISER' and org.name = cmp.marca
where lower(usr.email) = lower('gestor@exemplo.pt')
  and org.agency_org_id = usr.organization_id;

-- 4. Conferir: tem de mostrar as 5 campanhas.
select cmp.title, cmp.advertiser_name, cmp.status, cmp.starts_on, cmp.ends_on, cmp.vehicles_confirmed, cmp.vehicles_required
from campaign cmp
where cmp.title like '[Postman]%'
  and cmp.agency_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'))
order by cmp.created_at desc;

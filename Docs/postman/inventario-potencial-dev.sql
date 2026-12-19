-- Só para desenvolvimento: prepara dados para testar a collection "via-media-inventario-potencial".
-- Cria a "Frota Postman Inventário" (aprovada) com quatro carros no distrito "Postman":
--   3 ativos (Sintra: STANDARD+GREEN e STANDARD; Cascais: PREMIUM) e 1 com documentos pendentes, que não conta.
-- Pode correr-se de novo (não duplica). Os km por zona vêm das campanhas reais (campaign_vehicle_km_daily).

insert into organization (id, type, name, nif, email, approval)
select gen_random_uuid(), 'FLEET', 'Frota Postman Inventário', '500000042', 'frota.inventario@exemplo.pt', 'APPROVED'
where not exists (select 1 from organization org where org.type = 'FLEET' and org.nif = '500000042');

insert into vehicle (id, owner_org_id, plate, brand, model, manufacture_year, body_type, district, municipality, status)
select gen_random_uuid(), org.id, vei.plate, 'Toyota', 'Corolla', 2022, 'SEDAN', 'Postman', vei.municipality, vei.status
from organization org
cross join (values ('PM-01-AA', 'Sintra', 'ACTIVE'),
                   ('PM-02-AA', 'Sintra', 'ACTIVE'),
                   ('PM-03-AA', 'Cascais', 'ACTIVE'),
                   ('PM-04-AA', 'Sintra', 'PENDING_DOCS')) vei (plate, municipality, status)
where org.type = 'FLEET'
  and org.nif = '500000042'
on conflict (plate) do nothing;

insert into vehicle_category (vehicle_id, category)
select veh.id, vca.category
from vehicle veh
join (values ('PM-01-AA', 'STANDARD'),
             ('PM-01-AA', 'GREEN'),
             ('PM-02-AA', 'STANDARD'),
             ('PM-03-AA', 'PREMIUM'),
             ('PM-04-AA', 'STANDARD')) vca (plate, category) on vca.plate = veh.plate
on conflict do nothing;

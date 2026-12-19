-- Só para desenvolvimento: prepara os dados para testar a collection "via-media-instaladores-da-agencia".
-- 1) Liga a função INSTALLERS ao plano da agência (todas as agências desse plano passam a tê-la).
-- 2) Cria a empresa instaladora "Instaladora Postman" (NIF 500000034), que trabalha só para outra agência ou para
--    nenhuma, para testar a ligação pelo NIF. Pode correr-se de novo.
-- Troque o e-mail abaixo pelo da pessoa da agência com que vai entrar (AGENCY_ADMIN ou AGENCY_USER).

-- 1. Função Instaladores no plano da agência.
insert into service_plan_feature (plan_id, feature)
select org.plan_id, 'INSTALLERS'
from "user" usr
join organization org on org.id = usr.organization_id
where lower(usr.email) = lower('gestor@exemplo.pt')
  and org.plan_id is not null
on conflict do nothing;

-- 2. Empresa instaladora que já existe (se ainda não existir).
insert into organization (id, type, name, nif, email, approval)
select gen_random_uuid(), 'INSTALLER_COMPANY', 'Instaladora Postman', '500000034', 'instaladora.postman@exemplo.pt', 'APPROVED'
where not exists (select 1 from organization org where org.type = 'INSTALLER_COMPANY' and org.nif = '500000034');

-- 3. Desligar a instaladora desta agência, para o pedido «Ligar um instalador que já existe» dar 201 outra vez.
delete
from organization_installer ois
where ois.installer_org_id = (select org.id from organization org where org.type = 'INSTALLER_COMPANY' and org.nif = '500000034')
  and ois.agency_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'));

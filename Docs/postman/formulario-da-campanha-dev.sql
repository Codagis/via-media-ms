-- Só para desenvolvimento: prepara os dados para testar a collection "via-media-formulario-da-campanha".
-- A validação da conta, a escolha do plano e os clientes ainda não têm endpoints (T-05.02, T-02.11 e T-02.05).
-- Troque o e-mail abaixo pelo da pessoa da agência com que vai entrar (AGENCY_ADMIN ou AGENCY_USER).

-- 1. Validar a agência (só contas validadas publicam) e dar-lhe o plano Profissional (com categorias e no-show).
update organization org
set approval        = 'APPROVED',
    approved_at     = now(),
    plan_id         = '01930000-0000-7000-8000-000000000102',
    service_package = 'WITH_PAYMENTS',
    updated_at      = now()
where org.id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'));

-- 2. Criar a marca cliente da agência (se ainda não existir) e mostrar o id para a variável advertiserOrgId.
insert into organization (id, type, name, nif, email, approval, agency_org_id)
select gen_random_uuid(), 'ADVERTISER', 'Marca Cliente de Teste', '503504564', 'marca.cliente@exemplo.pt', 'APPROVED', usr.organization_id
from "user" usr
where lower(usr.email) = lower('gestor@exemplo.pt')
on conflict do nothing;

select org.id advertiser_org_id, org.name
from organization org
where org.type = 'ADVERTISER'
  and org.agency_org_id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('gestor@exemplo.pt'));

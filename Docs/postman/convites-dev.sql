-- Só para desenvolvimento: cria uma frota de exemplo, um link de convite dessa frota e um convite de ativação de
-- uma empresa de publicidade criada pela Via Media, para testar a collection "via-media-convites".
-- Os links são guardados só pelo resumo SHA-256 do token; os tokens em claro são os da collection:
--   frota-convite-dev   -> GET/POST /api/v1/invitations/frota-convite-dev
--   conta-convite-dev   -> GET/POST /api/v1/account-invites/conta-convite-dev
-- Pode correr de novo para repor os dois convites como por usar (validade de 7 dias). Depois de ativar a conta,
-- para a ativar outra vez mude o NIF (9 algarismos com dígito de controlo) e o e-mail do convite abaixo.
-- Precisa de um administrador da Via Media (criado no primeiro arranque da API).

insert into organization (id, type, name, nif, email, approval)
values ('01930000-0000-7000-8000-0000000d0001', 'FLEET', 'Frota de Exemplo', '509191908', 'geral@frota-exemplo.pt', 'APPROVED')
on conflict (id) do nothing;

insert into fleet_invitation (id, fleet_org_id, contact_email, token_hash, expires_at)
values ('01930000-0000-7000-8000-0000000d0002', '01930000-0000-7000-8000-0000000d0001', 'motorista@exemplo.pt',
        encode(sha256('frota-convite-dev'::bytea), 'hex'), now() + interval '7 days')
on conflict (id) do update set status = 'PENDING', accepted_user_id = null, expires_at = excluded.expires_at;

insert into account_invite (id, kind, company_name, nif, name, email, phone, token_hash, expires_at, created_by)
select '01930000-0000-7000-8000-0000000d0003', 'AGENCY', 'Agência de Exemplo, Lda.', '509191916', 'Responsável de Exemplo',
       'responsavel@agencia-exemplo.pt', '912345678', encode(sha256('conta-convite-dev'::bytea), 'hex'), now() + interval '7 days', usr.id
from "user" usr
join user_role rol on rol.user_id = usr.id and rol.role = 'PLATFORM_ADMIN'
order by usr.created_at
limit 1
on conflict (id) do update set status = 'PENDING', accepted_user_id = null, accepted_at = null, expires_at = excluded.expires_at;

insert into account_invite_role (invite_id, role)
values ('01930000-0000-7000-8000-0000000d0003', 'AGENCY_ADMIN')
on conflict do nothing;

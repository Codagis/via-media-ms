-- Só para desenvolvimento: prepara os estados da conta para testar a collection "via-media-estado-da-conta".
-- A decisão sobre a conta e o envio dos avisos ainda não têm endpoints (T-08.02 e T-08.05): por isso são feitos aqui.
-- Troque o e-mail abaixo pelo da pessoa com que vai entrar (por exemplo, a do cadastro de empresa ou do independente).
-- Precisa de um administrador da Via Media (criado no primeiro arranque da API).

-- 1. Recusar a conta da pessoa, com o motivo (critério 3: vê o motivo e reenvia).
update organization org
set approval      = 'REJECTED',
    approval_note = 'A certidão permanente está caducada. Envie uma certidão atualizada.',
    approved_at   = now(),
    approved_by   = (select usr.id from "user" usr join user_role rol on rol.user_id = usr.id
                     where rol.role = 'PLATFORM_ADMIN' order by usr.created_at limit 1)
where org.id = (select usr.organization_id from "user" usr where lower(usr.email) = lower('motorista@exemplo.pt'));

-- 2. Enviar à pessoa um aviso de bloqueio (aparece em GET /api/v1/me/blocked-account). Para bloquear a pessoa, use
--    na collection "Via Media · Bloquear a pessoa" (POST /api/v1/admin/users/{id}/block).
insert into account_alert (id, user_id, kind, reason, message, sent_by)
select gen_random_uuid(), usr.id, 'BLOCK', 'Pagamentos em atraso.',
       'A sua conta foi bloqueada por pagamentos em atraso. Pode consultar o histórico e recorrer.',
       (select adm.id from "user" adm join user_role rol on rol.user_id = adm.id
        where rol.role = 'PLATFORM_ADMIN' order by adm.created_at limit 1)
from "user" usr
where lower(usr.email) = lower('motorista@exemplo.pt');

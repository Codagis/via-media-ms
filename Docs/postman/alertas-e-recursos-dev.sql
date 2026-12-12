-- Só para desenvolvimento: prepara os dados para testar a collection "via-media-alertas-e-recursos".
-- O envio do alerta e a decisão do recurso pela Via Media ainda não têm endpoints (T-08.12): por isso são feitos aqui.
-- Troque o e-mail abaixo pelo da pessoa com que vai entrar.
-- Precisa de um administrador da Via Media (criado no primeiro arranque da API).

-- 1. Enviar à pessoa um alerta com prazo para corrigir (aparece em GET /api/v1/me/account-alerts).
insert into account_alert (id, user_id, kind, reason, message, deadline, sent_by)
select gen_random_uuid(), usr.id, 'WARNING', 'Carro sem o vinil da campanha.',
       'O vinil da campanha não está no carro. Recoloque-o até ao prazo indicado ou responda com a sua justificação.',
       current_date + 7,
       (select adm.id from "user" adm join user_role rol on rol.user_id = adm.id
        where rol.role = 'PLATFORM_ADMIN' order by adm.created_at limit 1)
from "user" usr
where lower(usr.email) = lower('motorista@exemplo.pt');

-- 2. Aceitar o recurso pendente mais recente da pessoa (o alerta sai: fica encerrado com a resposta).
update account_alert alr
set appeal_status     = 'ACCEPTED',
    appeal_answer     = 'Comprovativo aceite. O alerta foi retirado.',
    appeal_decided_at = now(),
    appeal_decided_by = (select adm.id from "user" adm join user_role rol on rol.user_id = adm.id
                         where rol.role = 'PLATFORM_ADMIN' order by adm.created_at limit 1),
    active            = false,
    closed_note       = 'Comprovativo aceite. O alerta foi retirado.',
    closed_at         = now()
where alr.id = (select alr2.id from account_alert alr2 join "user" usr on usr.id = alr2.user_id
                where lower(usr.email) = lower('motorista@exemplo.pt') and alr2.appeal_status = 'PENDING'
                order by alr2.appeal_submitted_at desc limit 1);

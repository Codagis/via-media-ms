-- Só para desenvolvimento: cria notificações por ler para testar a collection "via-media-notificacoes".
-- Os outros módulos ainda não disparam avisos pela API (usam NotificationService.notify): por isso são criadas aqui.
-- Troque o e-mail abaixo pelo da pessoa com que vai entrar.

insert into notification (id, user_id, title, body, link, created_at, updated_at)
select gen_random_uuid(), usr.id, ntf.title, ntf.body, ntf.link, now() - ntf.idade, now() - ntf.idade
from "user" usr
cross join (values
    ('Bem-vindo à Via Media', 'A sua conta está pronta a usar.', null, interval '2 hours'),
    ('Documento aprovado', 'O certificado de matrícula foi aprovado.', '/documents', interval '1 hour'),
    ('Nova campanha', 'Há uma campanha disponível para o seu carro.', '/offers', interval '5 minutes')
) as ntf (title, body, link, idade)
where lower(usr.email) = lower('motorista@exemplo.pt');

-- T-01.02 Central de notificações: o texto nunca fica vazio e o link aponta sempre para um ecrã da própria aplicação.
alter table notification
	add constraint ck_notification_title check (btrim(title) <> ''),
	add constraint ck_notification_body check (btrim(body) <> ''),
	add constraint ck_notification_link check (link is null or (link like '/%' and link not like '//%'));

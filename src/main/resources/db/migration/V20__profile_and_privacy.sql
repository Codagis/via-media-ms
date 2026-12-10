-- O meu perfil e segurança (T-01.01): preferências de notificação, encerramento da conta e limpeza RGPD (PA-12).

-- Preferências de notificação (US-19.03): só as novas campanhas e o marketing podem ser desligados; as
-- confirmações, os pagamentos, os alertas e os bloqueios seguem sempre.
alter table "user" add column notify_new_campaigns boolean not null default true;
alter table "user" add column notify_marketing     boolean not null default true;

-- Encerramento da conta (US-22.03): a pessoa fica anonimizada e sem acesso, e o registo fica (os dados fiscais
-- guardam-se 10 anos). A data conta para apagar os documentos de identificação um ano depois (PA-12).
alter table "user" add column closed_at timestamptz;
alter table "user" drop constraint user_status_check;
alter table "user" add constraint ck_user_status check (status in ('ACTIVE','SUSPENDED','BLOCKED','CLOSED'));
alter table "user" add constraint ck_user_closed check ((status = 'CLOSED') = (closed_at is not null));
-- A conta encerrada perde a ligação ao Keycloak: o token antigo deixa de corresponder a alguém.
alter table "user" add constraint ck_user_closed_unlinked check (status <> 'CLOSED' or external_subject is null);

create index ix_user_closed on "user" (closed_at) where status = 'CLOSED';

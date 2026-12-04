-- -----------------------------------------------------------------------------------------------------
-- moderation: alertas de suspensão, bloqueios e recursos
-- -----------------------------------------------------------------------------------------------------
create table account_alert (
	id                  uuid          primary key,
	user_id             uuid          not null references "user" (id) on delete cascade,
	kind                varchar(10)   not null check (kind in ('WARNING','BLOCK')),
	reason              varchar(300)  not null,
	message             text          not null,
	deadline            date,
	sent_by             uuid          not null references "user" (id),
	seen_at             timestamptz,
	active              boolean       not null default true,
	closed_note         varchar(1000),
	closed_at           timestamptz,
	appeal_text         varchar(2000),
	appeal_submitted_at timestamptz,
	appeal_status       varchar(10)   check (appeal_status in ('PENDING','ACCEPTED','REJECTED')),
	appeal_answer       varchar(2000),
	appeal_decided_at   timestamptz,
	appeal_decided_by   uuid          references "user" (id),
	created_at          timestamptz   not null default now(),
	updated_at          timestamptz   not null default now(),
	version             bigint        not null default 0,
	constraint ck_account_alert_deadline check (kind <> 'WARNING' or deadline is not null),
	constraint ck_account_alert_appeal check (appeal_status is null or appeal_text is not null)
);

create index ix_account_alert_user on account_alert (user_id, created_at desc);
create index ix_account_alert_active on account_alert (user_id) where active;
-- Recursos por decidir.
create index ix_account_alert_appeal_pending on account_alert (appeal_submitted_at) where appeal_status = 'PENDING';

create table alert_template (
	id         uuid        primary key,
	kind       varchar(10) not null unique check (kind in ('WARNING','BLOCK')),
	body       text        not null,
	created_at timestamptz not null default now(),
	updated_at timestamptz not null default now(),
	version    bigint      not null default 0
);

-- -----------------------------------------------------------------------------------------------------
-- notification: caixa de notificações, entregas por e-mail/push e dispositivos de push
-- -----------------------------------------------------------------------------------------------------
create table notification (
	id         uuid          primary key,
	user_id    uuid          not null references "user" (id) on delete cascade,
	title      varchar(200)  not null,
	body       varchar(2000) not null,
	link       varchar(500),
	read_at    timestamptz,
	created_at timestamptz   not null default now(),
	updated_at timestamptz   not null default now(),
	version    bigint        not null default 0
);

create index ix_notification_user on notification (user_id, created_at desc);
-- Contador de não lidas.
create index ix_notification_unread on notification (user_id) where read_at is null;

create table notification_delivery (
	id              uuid          primary key,
	notification_id uuid          not null references notification (id) on delete cascade,
	channel         varchar(10)   not null check (channel in ('EMAIL','PUSH')),
	status          varchar(10)   not null default 'PENDING' check (status in ('PENDING','SENT','FAILED')),
	attempts        smallint      not null default 0 check (attempts >= 0),
	sent_at         timestamptz,
	last_error      varchar(1000),
	created_at      timestamptz   not null default now(),
	updated_at      timestamptz   not null default now(),
	version         bigint        not null default 0,
	constraint uq_notification_delivery unique (notification_id, channel)
);

-- Fila de envio.
create index ix_notification_delivery_pending on notification_delivery (created_at) where status = 'PENDING';

create table push_device (
	id           uuid         primary key,
	user_id      uuid         not null references "user" (id) on delete cascade,
	platform     varchar(10)  not null check (platform in ('ANDROID','IOS','WEB')),
	token        varchar(512) not null unique,
	last_seen_at timestamptz  not null,
	created_at   timestamptz  not null default now(),
	updated_at   timestamptz  not null default now(),
	version      bigint       not null default 0
);

create index ix_push_device_user on push_device (user_id);

-- -----------------------------------------------------------------------------------------------------
-- identity: pessoas, níveis de acesso, cargos da equipa, convites e funil de registo
-- -----------------------------------------------------------------------------------------------------
create table team_role (
	id          uuid         primary key,
	name        varchar(80)  not null unique,
	description varchar(300) not null,
	built_in    boolean      not null default false,
	permissions jsonb        not null check (jsonb_typeof(permissions) = 'object'),
	created_at  timestamptz  not null default now(),
	updated_at  timestamptz  not null default now(),
	version     bigint       not null default 0
);

create table "user" (
	id                 uuid          primary key,
	organization_id    uuid          not null references organization (id),
	external_subject   varchar(255)  unique,  -- "sub" do fornecedor de identidade
	name               varchar(150)  not null,
	email              varchar(254)  not null,
	phone              varchar(20),
	nif                varchar(9)    check (nif ~ '^[0-9]{9}$'),
	status             varchar(10)   not null default 'ACTIVE' check (status in ('ACTIVE','SUSPENDED','BLOCKED')),
	status_reason      varchar(500),
	last_login_at      timestamptz,

	-- Motorista de frota com carro próprio: recebe da frota um valor mensal no seu IBAN.
	own_car            boolean       not null default false,
	monthly_amount     numeric(10,2) check (monthly_amount >= 0),
	iban               varchar(34)   check (iban ~ '^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$'),
	iban_proof_file_id uuid          references stored_file (id),
	iban_proof_url     varchar(2048) check (iban_proof_url ~ '^https://'),
	iban_status        varchar(10)   check (iban_status in ('PENDING','VALIDATED','REJECTED')),
	iban_note          varchar(500),

	-- Equipa da Via Media: cargo de base e permissões ajustadas só para esta pessoa.
	team_role_id       uuid          references team_role (id),
	permissions        jsonb         check (permissions is null or jsonb_typeof(permissions) = 'object'),

	created_at         timestamptz   not null default now(),
	updated_at         timestamptz   not null default now(),
	version            bigint        not null default 0,

	constraint ck_user_iban_status check (iban is null or iban_status is not null)
);

create unique index ux_user_email on "user" (lower(email));
create index ix_user_organization on "user" (organization_id);
create index ix_user_team_role on "user" (team_role_id) where team_role_id is not null;
create index ix_user_iban_pending on "user" (updated_at) where iban_status = 'PENDING';

create table user_role (
	user_id uuid        not null references "user" (id) on delete cascade,
	role    varchar(30) not null check (role in ('FLEET_MANAGER','FLEET_DRIVER','INDEPENDENT_DRIVER','INSTALLER','AGENCY_ADMIN',
	                                             'AGENCY_USER','ADVERTISER_USER','PLATFORM_ADMIN','PLATFORM_OPS','PLATFORM_FINANCE')),
	primary key (user_id, role)
);

create index ix_user_role_role on user_role (role);

-- Convites para criar contas (equipa, agências, marcas diretas, frotas, instaladores). Guarda-se só o hash do token.
create table account_invite (
	id               uuid         primary key,
	kind             varchar(15)  not null check (kind in ('TEAM','AGENCY','DIRECT_BRAND','FLEET','INSTALLER')),
	team_role_id     uuid         references team_role (id),
	permissions      jsonb        check (permissions is null or jsonb_typeof(permissions) = 'object'),
	company_name     varchar(200),
	nif              varchar(9)   check (nif ~ '^[0-9]{9}$'),
	name             varchar(150) not null,
	email            varchar(254) not null,
	phone            varchar(20),
	agency_org_id    uuid         references organization (id),
	token_hash       varchar(64)  not null unique,
	expires_at       timestamptz  not null,
	status           varchar(10)  not null default 'PENDING' check (status in ('PENDING','ACCEPTED','EXPIRED','CANCELLED')),
	created_by       uuid         not null references "user" (id),
	accepted_at      timestamptz,
	accepted_user_id uuid         references "user" (id),
	created_at       timestamptz  not null default now(),
	updated_at       timestamptz  not null default now(),
	version          bigint       not null default 0,
	constraint ck_account_invite_accepted check ((status = 'ACCEPTED') = (accepted_user_id is not null))
);

-- Um convite pendente por e-mail e tipo.
create unique index ux_account_invite_pending on account_invite (lower(email), kind) where status = 'PENDING';
create index ix_account_invite_status on account_invite (status, created_at desc);
create index ix_account_invite_expiry on account_invite (expires_at) where status = 'PENDING';

create table account_invite_role (
	invite_id uuid        not null references account_invite (id) on delete cascade,
	role      varchar(30) not null check (role in ('FLEET_MANAGER','FLEET_DRIVER','INDEPENDENT_DRIVER','INSTALLER','AGENCY_ADMIN',
	                                               'AGENCY_USER','ADVERTISER_USER','PLATFORM_ADMIN','PLATFORM_OPS','PLATFORM_FINANCE')),
	primary key (invite_id, role)
);

-- Funil de registo (onde as pessoas desistem ou dão erro), sem dados pessoais.
create table signup_track (
	id              uuid        primary key,
	type            varchar(15) not null check (type in ('FLEET','INDEPENDENT','AGENCY')),
	last_step       varchar(10) not null check (last_step in ('STARTED','ERROR','DONE')),
	error_group     varchar(80),
	organization_id uuid        references organization (id) on delete set null,
	created_at      timestamptz not null default now(),
	updated_at      timestamptz not null default now(),
	version         bigint      not null default 0
);

create index ix_signup_track_type_created on signup_track (type, created_at);

-- Referências a pessoas declaradas antes de "user" existir.
alter table stored_file      add constraint fk_stored_file_uploaded_by      foreign key (uploaded_by)  references "user" (id) on delete set null;
alter table pricing_rule_set add constraint fk_pricing_rule_set_created_by  foreign key (created_by)   references "user" (id) on delete set null;
alter table organization     add constraint fk_organization_approved_by     foreign key (approved_by)  references "user" (id);
alter table iban_request     add constraint fk_iban_request_requested_by    foreign key (requested_by) references "user" (id);
alter table iban_request     add constraint fk_iban_request_decided_by      foreign key (decided_by)   references "user" (id);

-- Cada referência a um ficheiro guarda o id (integridade) e o link HTTPS do objeto na nuvem, sempre juntos.
alter table "user" add constraint ck_user_iban_proof_link check ((iban_proof_file_id is null) = (iban_proof_url is null));

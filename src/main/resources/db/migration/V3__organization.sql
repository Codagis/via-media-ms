-- -----------------------------------------------------------------------------------------------------
-- organization: contas (Via Media, agências, anunciantes, frotas, independentes e instaladores)
-- -----------------------------------------------------------------------------------------------------
create table organization (
	id                          uuid         primary key,
	type                        varchar(20)  not null check (type in ('PLATFORM','AGENCY','ADVERTISER','FLEET','INDEPENDENT','INSTALLER_COMPANY')),
	name                        varchar(200) not null,
	nif                         varchar(9)   not null check (nif ~ '^[0-9]{9}$'),
	email                       varchar(254) not null,
	address                     varchar(300),
	postal_code                 varchar(8)   check (postal_code ~ '^[0-9]{4}-[0-9]{3}$'),
	district                    varchar(60),
	municipality                varchar(80),
	manager_name                varchar(150),
	manager_email               varchar(254),
	manager_phone               varchar(20),

	approval                    varchar(10)  not null default 'PENDING' check (approval in ('PENDING','APPROVED','REJECTED')),
	approval_note               varchar(500),
	approved_at                 timestamptz,
	approved_by                 uuid,        -- FK para "user" em V4

	iban                        varchar(34)  check (iban ~ '^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$'),
	iban_proof_file_id          uuid         references stored_file (id),
	iban_proof_url              varchar(2048) check (iban_proof_url ~ '^https://'),
	payment_model               varchar(10)  check (payment_model in ('DIRECT','VIA_FLEET')),
	vat_regime                  varchar(10)  check (vat_regime in ('EXEMPT','NORMAL')),
	payout_tracking             boolean      not null default false,
	reputation                  smallint     check (reputation between 0 and 100),

	-- Padrões de instalação (empresa de publicidade)
	default_does_removal        boolean,
	default_removal_conditions  text,
	default_claim_days          smallint     check (default_claim_days between 0 and 365),
	default_damage_policy       varchar(20)  check (default_damage_policy in ('DO_NOT_APPLY','INSTALLER_DECIDES')),

	-- Marca própria (white label)
	white_label_logo_file_id    uuid         references stored_file (id),
	white_label_logo_url        varchar(2048) check (white_label_logo_url ~ '^https://'),
	white_label_primary_color   varchar(7)   check (white_label_primary_color ~ '^#[0-9A-Fa-f]{6}$'),
	white_label_secondary_color varchar(7)   check (white_label_secondary_color ~ '^#[0-9A-Fa-f]{6}$'),

	direct_brand                boolean      not null default false,
	agency_org_id               uuid         references organization (id),
	logo_file_id                uuid         references stored_file (id),
	logo_url                    varchar(2048) check (logo_url ~ '^https://'),
	plan_id                     uuid         references service_plan (id),
	service_package             varchar(15)  check (service_package in ('WITH_PAYMENTS','PLATFORM_ONLY')),
	payment_file_enabled        boolean      not null default false,

	created_at                  timestamptz  not null default now(),
	updated_at                  timestamptz  not null default now(),
	version                     bigint       not null default 0,

	-- Um anunciante pertence sempre a uma empresa de publicidade.
	constraint ck_organization_advertiser_agency check (type <> 'ADVERTISER' or agency_org_id is not null)
);

-- O mesmo NIF não se regista duas vezes no mesmo tipo de conta; anunciantes são únicos por agência.
create unique index ux_organization_type_nif on organization (type, nif) where type <> 'ADVERTISER';
create unique index ux_organization_advertiser_nif on organization (agency_org_id, nif) where type = 'ADVERTISER';
create index ix_organization_type_approval on organization (type, approval);
create index ix_organization_pending on organization (created_at) where approval = 'PENDING';
create index ix_organization_agency on organization (agency_org_id) where agency_org_id is not null;
create index ix_organization_plan on organization (plan_id) where plan_id is not null;
create index ix_organization_name_lower on organization (lower(name));

-- Empresas instaladoras que trabalham para cada empresa de publicidade.
create table organization_installer (
	installer_org_id uuid not null references organization (id) on delete cascade,
	agency_org_id    uuid not null references organization (id) on delete cascade,
	primary key (installer_org_id, agency_org_id)
);

create index ix_organization_installer_agency on organization_installer (agency_org_id);

-- Pedidos de mudança de IBAN (validados pela Via Media antes de entrarem em vigor).
create table iban_request (
	id              uuid        primary key,
	organization_id uuid        not null references organization (id) on delete cascade,
	iban            varchar(34) not null check (iban ~ '^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$'),
	proof_file_id   uuid        not null references stored_file (id),
	proof_url       varchar(2048) not null check (proof_url ~ '^https://'),
	status          varchar(10) not null default 'PENDING' check (status in ('PENDING','APPROVED','REJECTED')),
	note            varchar(500),
	requested_by    uuid,       -- FK para "user" em V4
	decided_at      timestamptz,
	decided_by      uuid,       -- FK para "user" em V4
	created_at      timestamptz not null default now(),
	updated_at      timestamptz not null default now(),
	version         bigint      not null default 0,
	constraint ck_iban_request_decision check ((status = 'PENDING') = (decided_at is null))
);

-- No máximo um pedido pendente por conta.
create unique index ux_iban_request_pending on iban_request (organization_id) where status = 'PENDING';
create index ix_iban_request_status on iban_request (status, created_at);

-- Histórico da reputação (0-100) das contas.
create table reputation_event (
	id              uuid         primary key,
	organization_id uuid         not null references organization (id) on delete cascade,
	delta           smallint     not null check (delta <> 0),
	reason          varchar(300) not null,
	campaign_id     uuid,        -- FK para campaign em V7
	created_at      timestamptz  not null default now()
);

create index ix_reputation_event_org on reputation_event (organization_id, created_at desc);

-- Cada referência a um ficheiro guarda o id (integridade) e o link HTTPS do objeto na nuvem, sempre juntos.
alter table organization add constraint ck_organization_iban_proof_link check ((iban_proof_file_id is null) = (iban_proof_url is null));
alter table organization add constraint ck_organization_white_label_logo_link check ((white_label_logo_file_id is null) = (white_label_logo_url is null));
alter table organization add constraint ck_organization_logo_link check ((logo_file_id is null) = (logo_url is null));
alter table iban_request add constraint ck_iban_request_proof_link check ((proof_file_id is null) = (proof_url is null));

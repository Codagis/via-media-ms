-- -----------------------------------------------------------------------------------------------------
-- fleet: veículos, catálogo de modelos, convites e ligações entre frotas e motoristas, repasses
-- -----------------------------------------------------------------------------------------------------
create table vehicle (
	id               uuid         primary key,
	owner_org_id     uuid         not null references organization (id),
	plate            varchar(8)   not null unique check (plate ~ '^[A-Z0-9]{2}-[A-Z0-9]{2}-[A-Z0-9]{2}$'),
	brand            varchar(60)  not null,
	model            varchar(80)  not null,
	manufacture_year smallint     not null check (manufacture_year between 1950 and 2100),
	body_type        varchar(40)  not null,
	district         varchar(60)  not null,
	municipality     varchar(80)  not null,
	habitual_zone    varchar(150),
	status           varchar(15)  not null default 'PENDING_DOCS' check (status in ('PENDING_DOCS','ACTIVE','SUSPENDED')),
	driver_id        uuid         references "user" (id) on delete set null,
	created_at       timestamptz  not null default now(),
	updated_at       timestamptz  not null default now(),
	version          bigint       not null default 0
);

create index ix_vehicle_owner on vehicle (owner_org_id, status);
-- Um motorista conduz um veículo de cada vez.
create unique index ux_vehicle_driver on vehicle (driver_id) where driver_id is not null;
-- Procura de veículos disponíveis por zona (campanhas por distrito/concelho).
create index ix_vehicle_location on vehicle (district, municipality) where status = 'ACTIVE';

create table vehicle_category (
	vehicle_id uuid        not null references vehicle (id) on delete cascade,
	category   varchar(10) not null check (category in ('STANDARD','GREEN','PLUS','PREMIUM')),
	primary key (vehicle_id, category)
);

create index ix_vehicle_category_category on vehicle_category (category);

-- Catálogo de marcas/modelos com as categorias Uber de cada um.
create table vehicle_catalog_model (
	id         uuid        primary key,
	brand      varchar(60) not null,
	model      varchar(80) not null,
	source     varchar(10) not null check (source in ('UBER','MANUAL')),
	created_at timestamptz not null default now(),
	updated_at timestamptz not null default now(),
	version    bigint      not null default 0
);

create unique index ux_vehicle_catalog_model on vehicle_catalog_model (lower(brand), lower(model));

create table vehicle_catalog_model_category (
	model_id uuid        not null references vehicle_catalog_model (id) on delete cascade,
	category varchar(10) not null check (category in ('STANDARD','GREEN','PLUS','COMFORT','BLACK')),
	primary key (model_id, category)
);

create table vehicle_catalog_update (
	id         uuid         primary key,
	source     varchar(10)  not null check (source in ('UBER','MANUAL')),
	changes    integer      not null check (changes >= 0),
	note       varchar(500),
	updated_by uuid         references "user" (id) on delete set null,
	created_at timestamptz  not null default now()
);

create index ix_vehicle_catalog_update_created on vehicle_catalog_update (created_at desc);

-- Pedido para incluir no catálogo um modelo que falta.
create table vehicle_request (
	id               uuid         primary key,
	organization_id  uuid         not null references organization (id) on delete cascade,
	requested_by     uuid         not null references "user" (id),
	brand            varchar(60)  not null,
	model            varchar(80)  not null,
	manufacture_year smallint     check (manufacture_year between 1950 and 2100),
	note             varchar(500),
	status           varchar(10)  not null default 'PENDING' check (status in ('PENDING','ADDED','REJECTED')),
	resolution       varchar(500),
	resolved_at      timestamptz,
	resolved_by      uuid         references "user" (id),
	created_at       timestamptz  not null default now(),
	updated_at       timestamptz  not null default now(),
	version          bigint       not null default 0
);

create index ix_vehicle_request_status on vehicle_request (status, created_at);
create index ix_vehicle_request_org on vehicle_request (organization_id);

create table vehicle_request_category (
	request_id uuid        not null references vehicle_request (id) on delete cascade,
	category   varchar(10) not null check (category in ('STANDARD','GREEN','PLUS','COMFORT','BLACK')),
	primary key (request_id, category)
);

-- Convite da frota a um motorista por e-mail (link de registo).
create table fleet_invitation (
	id               uuid         primary key,
	fleet_org_id     uuid         not null references organization (id) on delete cascade,
	contact_email    varchar(254),
	token_hash       varchar(64)  not null unique,
	expires_at       timestamptz  not null,
	status           varchar(10)  not null default 'PENDING' check (status in ('PENDING','ACCEPTED','EXPIRED')),
	accepted_user_id uuid         references "user" (id),
	created_at       timestamptz  not null default now(),
	updated_at       timestamptz  not null default now(),
	version          bigint       not null default 0
);

create index ix_fleet_invitation_fleet on fleet_invitation (fleet_org_id, status);

-- Convite de uma frota a um motorista já registado: transferência ou ligação de um independente.
create table fleet_invite (
	id           uuid        primary key,
	kind         varchar(10) not null check (kind in ('TRANSFER','LINK')),
	user_id      uuid        not null references "user" (id) on delete cascade,
	fleet_org_id uuid        not null references organization (id) on delete cascade,
	from_org_id  uuid        references organization (id),
	status       varchar(10) not null default 'PENDING' check (status in ('PENDING','ACCEPTED','DECLINED')),
	answered_at  timestamptz,
	created_at   timestamptz not null default now(),
	updated_at   timestamptz not null default now(),
	version      bigint      not null default 0
);

create unique index ux_fleet_invite_pending on fleet_invite (user_id, fleet_org_id) where status = 'PENDING';
create index ix_fleet_invite_fleet on fleet_invite (fleet_org_id, status);

-- Independente ligado a uma frota (a frota vê-o e pode convidá-lo para campanhas).
create table fleet_link (
	id                 uuid        primary key,
	fleet_org_id       uuid        not null references organization (id) on delete cascade,
	independent_org_id uuid        not null references organization (id) on delete cascade,
	user_id            uuid        not null references "user" (id) on delete cascade,
	created_at         timestamptz not null default now(),
	constraint uq_fleet_link unique (fleet_org_id, independent_org_id)
);

create index ix_fleet_link_independent on fleet_link (independent_org_id);

-- Pedido de mudança de tipo de conta (independente <-> frota), tratado pela Via Media.
create table change_request (
	id              uuid          primary key,
	user_id         uuid          not null references "user" (id) on delete cascade,
	organization_id uuid          not null references organization (id) on delete cascade,
	target          varchar(15)   not null check (target in ('INDEPENDENT','FLEET')),
	note            varchar(1000) not null,
	status          varchar(10)   not null default 'PENDING' check (status in ('PENDING','DONE')),
	resolution      varchar(1000),
	resolved_at     timestamptz,
	resolved_by     uuid          references "user" (id),
	created_at      timestamptz   not null default now(),
	updated_at      timestamptz   not null default now(),
	version         bigint        not null default 0
);

create unique index ux_change_request_pending on change_request (user_id) where status = 'PENDING';
create index ix_change_request_status on change_request (status, created_at);

-- Conversão adiada (aplicada quando termina a campanha em curso).
create table pending_conversion (
	id           uuid        primary key,
	user_id      uuid        not null unique references "user" (id) on delete cascade,
	vehicle_id   uuid        not null references vehicle (id) on delete cascade,
	campaign_id  uuid        not null, -- FK para campaign em V7
	payload      jsonb       not null check (jsonb_typeof(payload) = 'object'),
	effective_on date        not null,
	executed_at  timestamptz,
	created_at   timestamptz not null default now(),
	updated_at   timestamptz not null default now(),
	version      bigint      not null default 0
);

create index ix_pending_conversion_due on pending_conversion (effective_on) where executed_at is null;

-- Valor mensal que a frota repassa aos motoristas numa campanha.
create table fleet_repasse_rate (
	id             uuid          primary key,
	fleet_org_id   uuid          not null references organization (id) on delete cascade,
	campaign_id    uuid          not null, -- FK para campaign em V7
	monthly_amount numeric(10,2) not null check (monthly_amount >= 0),
	created_at     timestamptz   not null default now(),
	updated_at     timestamptz   not null default now(),
	version        bigint        not null default 0,
	constraint uq_fleet_repasse_rate unique (fleet_org_id, campaign_id)
);

-- Repasse pago pela frota a um motorista num mês (registo; o dinheiro sai fora da plataforma).
create table fleet_driver_payment (
	id              uuid          primary key,
	fleet_org_id    uuid          not null references organization (id) on delete cascade,
	driver_user_id  uuid          not null references "user" (id),
	campaign_id     uuid          not null, -- FK para campaign em V7
	reference_month date          not null check (extract(day from reference_month) = 1),
	amount          numeric(10,2) not null check (amount >= 0),
	paid_at         timestamptz   not null,
	paid_by         uuid          not null references "user" (id),
	created_at      timestamptz   not null default now(),
	updated_at      timestamptz   not null default now(),
	version         bigint        not null default 0,
	constraint uq_fleet_driver_payment unique (driver_user_id, campaign_id, reference_month)
);

create index ix_fleet_driver_payment_fleet on fleet_driver_payment (fleet_org_id, reference_month);

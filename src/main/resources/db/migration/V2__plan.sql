-- -----------------------------------------------------------------------------------------------------
-- plan: planos das empresas de publicidade, cobranças da Via Media e regras de preço das campanhas
-- -----------------------------------------------------------------------------------------------------
create table service_plan (
	id                uuid          primary key,
	name              varchar(80)   not null unique,
	description       varchar(500)  not null,
	price_per_vehicle numeric(10,2) not null check (price_per_vehicle >= 0),
	archived          boolean       not null default false,
	created_at        timestamptz   not null default now(),
	updated_at        timestamptz   not null default now(),
	version           bigint        not null default 0
);

create table service_plan_feature (
	plan_id uuid        not null references service_plan (id) on delete cascade,
	feature varchar(30) not null check (feature in ('CAMPAIGNS','KM_TRACKING','MUNICIPAL_LICENSES','BATCH_PAYMENTS',
	                                                'VIA_MEDIA_PAYMENTS','CATEGORIES','INSTALLERS','NO_SHOW')),
	primary key (plan_id, feature)
);

-- Versões das regras de preço: só uma ativa; as antigas ficam para explicar orçamentos passados.
create table pricing_rule_set (
	id         uuid        primary key,
	rules      jsonb       not null check (jsonb_typeof(rules) = 'object'),
	active     boolean     not null default false,
	created_by uuid,       -- FK para "user" em V4
	created_at timestamptz not null default now(),
	updated_at timestamptz not null default now(),
	version    bigint      not null default 0
);

create unique index ux_pricing_rule_set_active on pricing_rule_set (active) where active;
-- plan_charge é criado em V7 (depende de campaign).

-- -----------------------------------------------------------------------------------------------------
-- campaign: campanhas, zonas, contrato, ofertas, veículos alocados, convites, desistências e incidentes
-- -----------------------------------------------------------------------------------------------------
create table campaign (
	id                    uuid          primary key,
	agency_org_id         uuid          not null references organization (id),
	advertiser_org_id     uuid          references organization (id),
	advertiser_name       varchar(200)  not null,
	title                 varchar(200)  not null,
	logo_file_id          uuid          references stored_file (id),
	logo_url              varchar(2048) check (logo_url ~ '^https://'),
	brand_color           varchar(7)    check (brand_color ~ '^#[0-9A-Fa-f]{6}$'),
	conditions            text,

	-- Dinheiro para o participante
	monthly_amount        numeric(10,2) not null check (monthly_amount >= 0),
	amount_per_vehicle    numeric(12,2) not null check (amount_per_vehicle >= 0),
	payment_plan_kind     varchar(10)   not null check (payment_plan_kind in ('SINGLE','MONTHLY')),
	payment_date          date,
	payment_day           smallint      check (payment_day between 1 and 31),
	payment_by            varchar(10)   not null check (payment_by in ('VIA_MEDIA','AGENCY')),

	-- Período e vagas
	starts_on             date          not null,
	ends_on               date          not null,
	vehicles_required     integer       not null check (vehicles_required > 0),
	vehicles_confirmed    integer       not null default 0,
	audience              varchar(15)   not null default 'ALL' check (audience in ('ALL','FLEETS','INDEPENDENTS')),
	enrollment_closed     boolean       not null default false,

	-- Aplicação do vinil
	interior_items        text[],
	vinyl_size            varchar(6)    not null check (vinyl_size in ('SMALL','MEDIUM','LARGE')),
	min_daily_km          integer       check (min_daily_km >= 0),
	install_rules         text[],
	damage_policy         varchar(20)   not null check (damage_policy in ('DO_NOT_APPLY','INSTALLER_DECIDES')),

	-- Instalação e remoção
	installation_date     date          not null,
	installation_time     time(0)       not null,
	installation_location varchar(300)  not null,
	removal_date          date,
	removal_time          time(0),
	removal_location      varchar(300),
	removal_by_installer  boolean       not null default false,
	removal_conditions    text,
	claim_days            smallint      check (claim_days between 0 and 365),

	-- Estado e plano no momento da publicação (fotografia: não muda se o plano mudar)
	status                varchar(12)   not null default 'DRAFT' check (status in ('DRAFT','PUBLISHED','OPEN','FILLED','INSTALLING',
	                                                                                 'ACTIVE','REMOVING','COMPLETED','CANCELLED')),
	plan_name             varchar(80),
	plan_fee_per_vehicle  numeric(10,2) check (plan_fee_per_vehicle >= 0),
	no_show_checks        boolean       not null default false,
	quote                 jsonb         check (quote is null or jsonb_typeof(quote) = 'object'),

	published_at          timestamptz,
	filled_at             timestamptz,
	started_at            timestamptz,
	completed_at          timestamptz,
	cancelled_at          timestamptz,
	created_at            timestamptz   not null default now(),
	updated_at            timestamptz   not null default now(),
	version               bigint        not null default 0,

	constraint ck_campaign_period       check (ends_on >= starts_on),
	constraint ck_campaign_installation check (installation_date <= ends_on),
	constraint ck_campaign_removal      check (removal_date is null or removal_date >= installation_date),
	constraint ck_campaign_confirmed    check (vehicles_confirmed between 0 and vehicles_required),
	constraint ck_campaign_single_pay   check (payment_plan_kind <> 'SINGLE' or payment_date is not null),
	constraint ck_campaign_monthly_pay  check (payment_plan_kind <> 'MONTHLY' or payment_day is not null),
	constraint ck_campaign_removal_plan check (not removal_by_installer or removal_date is not null)
);

create index ix_campaign_agency on campaign (agency_org_id, status);
create index ix_campaign_advertiser on campaign (advertiser_org_id) where advertiser_org_id is not null;
-- Campanhas abertas para inscrição (lista dos participantes).
create index ix_campaign_open on campaign (starts_on) where status in ('PUBLISHED','OPEN') and not enrollment_closed;
-- Tarefas agendadas (início, fim, remoção).
create index ix_campaign_status_dates on campaign (status, starts_on, ends_on);

create table campaign_category (
	campaign_id uuid        not null references campaign (id) on delete cascade,
	category    varchar(10) not null check (category in ('STANDARD','GREEN','PLUS','PREMIUM')),
	primary key (campaign_id, category)
);

create table campaign_application_type (
	campaign_id      uuid        not null references campaign (id) on delete cascade,
	application_type varchar(25) not null check (application_type in ('FRONT_DOORS','REAR_DOORS','FRONT_FENDERS',
	                                                                   'ROOF','WINDSHIELD','REAR_WINDOW','INTERIOR','FULL_WRAP')),
	primary key (campaign_id, application_type)
);

create table campaign_zone (
	id                      uuid        primary key,
	campaign_id             uuid        not null references campaign (id) on delete cascade,
	scope                   varchar(15) not null check (scope in ('NATIONAL','DISTRICT','MUNICIPALITY')),
	district                varchar(60),
	municipality            varchar(80),
	vehicles                integer     not null check (vehicles > 0),
	excluded_municipalities text[],
	constraint ck_campaign_zone_scope check (
		(scope = 'NATIONAL'     and district is null     and municipality is null) or
		(scope = 'DISTRICT'     and district is not null and municipality is null) or
		(scope = 'MUNICIPALITY' and district is not null and municipality is not null))
);

create unique index ux_campaign_zone on campaign_zone (campaign_id, scope, district, municipality) nulls not distinct;

-- Contrato (termos) de cada versão da campanha: imutável, com hash para provar o que foi aceite.
create table campaign_contract (
	id               uuid        primary key,
	campaign_id      uuid        not null references campaign (id) on delete cascade,
	contract_version integer     not null check (contract_version > 0),
	terms            jsonb       not null check (jsonb_typeof(terms) = 'object'),
	sha256           varchar(64) not null check (sha256 ~ '^[0-9a-f]{64}$'),
	created_at       timestamptz not null default now(),
	constraint uq_campaign_contract_version unique (campaign_id, contract_version)
);

-- Oferta de uma frota/independente: quantos veículos dá e a aceitação dos termos.
create table offer (
	id                   uuid         primary key,
	campaign_id          uuid         not null references campaign (id) on delete cascade,
	organization_id      uuid         not null references organization (id),
	vehicles_offered     integer      not null check (vehicles_offered > 0),
	status               varchar(20)  not null default 'PLEDGED' check (status in ('PLEDGED','ACCEPTED','VEHICLES_ASSIGNED','EXPIRED','WITHDRAWN')),
	accepted_contract_id uuid         references campaign_contract (id),
	accepted_sha256      varchar(64),
	accepted_ip          varchar(45),
	accepted_user_agent  varchar(500),
	accepted_at          timestamptz,
	accepted_by          uuid         references "user" (id),
	created_at           timestamptz  not null default now(),
	updated_at           timestamptz  not null default now(),
	version              bigint       not null default 0,
	constraint ck_offer_acceptance check (
		accepted_at is null or (accepted_contract_id is not null and accepted_sha256 is not null and accepted_by is not null))
);

-- Uma oferta em vigor por conta e campanha.
create unique index ux_offer_active on offer (campaign_id, organization_id) where status in ('PLEDGED','ACCEPTED','VEHICLES_ASSIGNED');
create index ix_offer_organization on offer (organization_id, status);

-- Veículo alocado a uma campanha: a reserva, a confirmação 72/48/24 h, a instalação e a execução.
create table campaign_vehicle (
	id                        uuid          primary key,
	campaign_id               uuid          not null references campaign (id) on delete cascade,
	offer_id                  uuid          not null references offer (id),
	organization_id           uuid          not null references organization (id),
	vehicle_id                uuid          not null references vehicle (id),
	plate                     varchar(8)    not null,
	vehicle_label             varchar(150)  not null,
	category                  varchar(10)   not null check (category in ('STANDARD','GREEN','PLUS','PREMIUM')),
	zone_id                   uuid          not null references campaign_zone (id),
	driver_id                 uuid          references "user" (id),
	substitute_of_id          uuid          references campaign_vehicle (id),

	status                    varchar(25)   not null default 'RESERVED' check (status in ('RESERVED','AWAITING_CONFIRMATION','CONFIRMED',
	                                              'FINAL_CONFIRMED','INSTALLED','ACTIVE','REMOVED','COMPLETED','RELEASED','NO_SHOW',
	                                              'REJECTED_DAMAGE','INCIDENT')),
	status_changed_at         timestamptz   not null,
	by_fleet                  boolean       not null default false,
	via_fleet                 boolean       not null default false,
	damage_policy             varchar(20)   not null check (damage_policy in ('DO_NOT_APPLY','INSTALLER_DECIDES')),

	slot_date                 date          not null,
	slot_time                 time(0)       not null,
	slot_location             varchar(300)  not null,
	booked_from               date          not null,
	booked_to                 date          not null,

	confirmation_requested_at timestamptz,
	confirmation_answered_at  timestamptz,
	confirmation_answer       varchar(15)   check (confirmation_answer in ('ACCEPTED','DECLINED','NO_RESPONSE')),
	final_reminder_sent_at    timestamptz,

	installed_at              timestamptz,
	removed_at                timestamptz,
	claim_deadline            timestamptz,
	km_total                  numeric(12,2) not null default 0 check (km_total >= 0),

	created_at                timestamptz   not null default now(),
	updated_at                timestamptz   not null default now(),
	version                   bigint        not null default 0,

	constraint ck_campaign_vehicle_booking check (booked_to >= booked_from),
	constraint ck_campaign_vehicle_substitute check (substitute_of_id is null or substitute_of_id <> id),
	-- Sem dupla reserva: o mesmo veículo não pode ocupar duas campanhas em datas que se sobreponham.
	constraint ex_campaign_vehicle_no_double_booking exclude using gist (
		vehicle_id with =,
		daterange(booked_from, booked_to, '[]') with &&
	) where (status in ('RESERVED','AWAITING_CONFIRMATION','CONFIRMED','FINAL_CONFIRMED','INSTALLED','ACTIVE','INCIDENT'))
);

create index ix_campaign_vehicle_campaign on campaign_vehicle (campaign_id, status);
create index ix_campaign_vehicle_organization on campaign_vehicle (organization_id, status);
create index ix_campaign_vehicle_vehicle on campaign_vehicle (vehicle_id);
create index ix_campaign_vehicle_driver on campaign_vehicle (driver_id, status) where driver_id is not null;
create index ix_campaign_vehicle_offer on campaign_vehicle (offer_id);
create index ix_campaign_vehicle_zone on campaign_vehicle (zone_id);
create index ix_campaign_vehicle_substitute on campaign_vehicle (substitute_of_id) where substitute_of_id is not null;
-- Agenda do instalador e lembretes 72/48/24 h.
create index ix_campaign_vehicle_slot on campaign_vehicle (slot_date, slot_time)
	where status in ('RESERVED','AWAITING_CONFIRMATION','CONFIRMED','FINAL_CONFIRMED');

-- Convite da frota a um motorista para levar um veículo a uma campanha.
create table campaign_invite (
	id           uuid        primary key,
	campaign_id  uuid        not null references campaign (id) on delete cascade,
	fleet_org_id uuid        not null references organization (id),
	user_id      uuid        not null references "user" (id),
	vehicle_id   uuid        not null references vehicle (id),
	status       varchar(10) not null default 'PENDING' check (status in ('PENDING','ACCEPTED','DECLINED')),
	answered_at  timestamptz,
	created_at   timestamptz not null default now(),
	updated_at   timestamptz not null default now(),
	version      bigint      not null default 0
);

create unique index ux_campaign_invite_pending on campaign_invite (campaign_id, vehicle_id) where status = 'PENDING';
create index ix_campaign_invite_user on campaign_invite (user_id, status);
create index ix_campaign_invite_fleet on campaign_invite (fleet_org_id, campaign_id);

-- Pedido de desistência de um participante, com justificação e decisão da Via Media.
create table withdrawal (
	id                  uuid          primary key,
	campaign_vehicle_id uuid          not null references campaign_vehicle (id) on delete cascade,
	user_id             uuid          not null references "user" (id),
	reason              varchar(2000) not null,
	attachment_file_id  uuid          references stored_file (id),
	attachment_url      varchar(2048) check (attachment_url ~ '^https://'),
	declaration         text,
	status              varchar(10)   not null default 'PENDING' check (status in ('PENDING','ACCEPTED','WARNED','SUSPENDED','BLOCKED')),
	decision_note       varchar(1000),
	decided_by          uuid          references "user" (id),
	decided_at          timestamptz,
	created_at          timestamptz   not null default now(),
	updated_at          timestamptz   not null default now(),
	version             bigint        not null default 0
);

create unique index ux_withdrawal_pending on withdrawal (campaign_vehicle_id) where status = 'PENDING';
create index ix_withdrawal_status on withdrawal (status, created_at);
create index ix_withdrawal_user on withdrawal (user_id);

create table incident (
	id                  uuid          primary key,
	campaign_vehicle_id uuid          not null references campaign_vehicle (id) on delete cascade,
	reporter_id         uuid          not null references "user" (id),
	type                varchar(20)   not null check (type in ('ACCIDENT','VINYL_DAMAGE','VEHICLE_REPLACEMENT','IMMOBILIZATION','BREAKDOWN','OTHER')),
	description         varchar(2000) not null,
	status              varchar(10)   not null default 'OPEN' check (status in ('OPEN','RESOLVED')),
	resolution          varchar(1000),
	resolved_by         uuid          references "user" (id),
	resolved_at         timestamptz,
	created_at          timestamptz   not null default now(),
	updated_at          timestamptz   not null default now(),
	version             bigint        not null default 0
);

create index ix_incident_campaign_vehicle on incident (campaign_vehicle_id);
create index ix_incident_open on incident (created_at) where status = 'OPEN';

-- Cobrança do plano à empresa de publicidade (por carro ativo e por mês).
create table plan_charge (
	id                uuid          primary key,
	agency_org_id     uuid          not null references organization (id),
	campaign_id       uuid          not null references campaign (id) on delete cascade,
	plan_id           uuid          references service_plan (id) on delete set null,
	plan_name         varchar(80)   not null,
	installment       smallint      not null check (installment > 0),
	vehicles          integer       not null check (vehicles >= 0),
	months            smallint      not null check (months > 0),
	price_per_vehicle numeric(10,2) not null check (price_per_vehicle >= 0),
	amount            numeric(12,2) not null check (amount >= 0),
	due_on            date          not null,
	status            varchar(10)   not null default 'PENDING' check (status in ('PENDING','PAID')),
	paid_at           timestamptz,
	created_at        timestamptz   not null default now(),
	updated_at        timestamptz   not null default now(),
	version           bigint        not null default 0,
	constraint uq_plan_charge unique (campaign_id, installment),
	constraint ck_plan_charge_paid check ((status = 'PAID') = (paid_at is not null))
);

create index ix_plan_charge_agency on plan_charge (agency_org_id, status, due_on);

-- Referências a campanhas declaradas antes de campaign existir.
alter table reputation_event     add constraint fk_reputation_event_campaign     foreign key (campaign_id) references campaign (id) on delete set null;
alter table pending_conversion   add constraint fk_pending_conversion_campaign   foreign key (campaign_id) references campaign (id) on delete cascade;
alter table fleet_repasse_rate   add constraint fk_fleet_repasse_rate_campaign   foreign key (campaign_id) references campaign (id) on delete cascade;
alter table fleet_driver_payment add constraint fk_fleet_driver_payment_campaign foreign key (campaign_id) references campaign (id);

create index ix_fleet_repasse_rate_campaign on fleet_repasse_rate (campaign_id);
create index ix_fleet_driver_payment_campaign on fleet_driver_payment (campaign_id);

-- Cada referência a um ficheiro guarda o id (integridade) e o link HTTPS do objeto na nuvem, sempre juntos.
alter table campaign add constraint ck_campaign_logo_link check ((logo_file_id is null) = (logo_url is null));
alter table withdrawal add constraint ck_withdrawal_attachment_link check ((attachment_file_id is null) = (attachment_url is null));

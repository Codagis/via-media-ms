-- -----------------------------------------------------------------------------------------------------
-- installation: dispositivos de captura, nonces, fotografias assinadas e registos de danos
-- -----------------------------------------------------------------------------------------------------
create table capture_device (
	id             uuid        primary key,
	user_id        uuid        not null references "user" (id) on delete cascade,
	platform       varchar(10) not null check (platform in ('ANDROID','IOS','WEB')),
	public_key_jwk jsonb       not null check (jsonb_typeof(public_key_jwk) = 'object'),
	key_thumbprint varchar(64) not null unique,
	attested       boolean     not null default false,
	revoked_at     timestamptz,
	created_at     timestamptz not null default now(),
	updated_at     timestamptz not null default now(),
	version        bigint      not null default 0
);

create index ix_capture_device_user on capture_device (user_id) where revoked_at is null;

-- Nonce de uso único emitido pelo servidor antes de cada fotografia (impede reenvio de fotos antigas).
create table capture_nonce (
	id         uuid        primary key,
	nonce      varchar(64) not null unique,
	user_id    uuid        not null references "user" (id) on delete cascade,
	expires_at timestamptz not null,
	used_at    timestamptz,
	created_at timestamptz not null default now(),
	updated_at timestamptz not null default now(),
	version    bigint      not null default 0
);

-- Limpeza dos nonces expirados.
create index ix_capture_nonce_expires on capture_nonce (expires_at);

-- Fotografia tirada no app: imutável, assinada pelo dispositivo, com hash, nonce e localização.
create table photo (
	id                  uuid        primary key,
	campaign_vehicle_id uuid        not null references campaign_vehicle (id) on delete cascade,
	kind                varchar(15) not null check (kind in ('PRE_INSTALL','POST_INSTALL','DAMAGE','PRE_REMOVAL','POST_REMOVAL','PAYMENT_PROOF')),
	angle               varchar(12) not null check (angle in ('FRONT','REAR','LEFT_SIDE','RIGHT_SIDE','DETAIL')),
	file_id             uuid        not null references stored_file (id),
	file_url            varchar(2048) not null check (file_url ~ '^https://'),
	sha256              varchar(64) not null check (sha256 ~ '^[0-9a-f]{64}$'),
	nonce               varchar(64) not null unique, -- nonce já usado; sem FK porque os nonces expirados são apagados
	captured_at         timestamptz not null,
	latitude            double precision check (latitude between -90 and 90),
	longitude           double precision check (longitude between -180 and 180),
	gps_accuracy_m      real        check (gps_accuracy_m >= 0),
	mock_location       boolean     not null default false,
	signature           text        not null,
	device_id           uuid        not null references capture_device (id),
	flagged             boolean     not null default false,
	flag_reasons        text[],
	taken_by            uuid        not null references "user" (id),
	created_at          timestamptz not null default now()
);

create index ix_photo_campaign_vehicle on photo (campaign_vehicle_id, kind);
create index ix_photo_flagged on photo (created_at) where flagged;
create index ix_photo_device on photo (device_id);

create table damage_record (
	id                  uuid          primary key,
	campaign_vehicle_id uuid          not null references campaign_vehicle (id) on delete cascade,
	note                varchar(1000) not null,
	photo_id            uuid          not null references photo (id),
	recorded_by         uuid          not null references "user" (id),
	created_at          timestamptz   not null default now()
);

create index ix_damage_record_campaign_vehicle on damage_record (campaign_vehicle_id);

-- Cada referência a um ficheiro guarda o id (integridade) e o link HTTPS do objeto na nuvem, sempre juntos.
alter table photo add constraint ck_photo_file_link check ((file_id is null) = (file_url is null));

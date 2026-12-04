-- =====================================================================================================
-- Via Media - esquema base
-- Convenções:
--   * Chaves UUID v7 geradas pela aplicação (ordenadas no tempo: inserções no fim do índice).
--   * Enumerações em varchar + CHECK (legível, e acrescentar um valor é só trocar o CHECK).
--   * Dinheiro em numeric (nunca float); datas/horas com fuso em timestamptz (guardadas em UTC).
--   * Referências entre módulos têm FK; os filhos de um agregado apagam em cascata.
-- =====================================================================================================

-- Exclusão por intervalo de datas (um veículo não pode estar em duas campanhas ao mesmo tempo).
create extension if not exists btree_gist;

-- -----------------------------------------------------------------------------------------------------
-- storage: ficheiros enviados para o armazenamento na nuvem (Cloudflare R2 ou Google Cloud Storage)
-- -----------------------------------------------------------------------------------------------------
create table stored_file (
	id            uuid          primary key,
	provider      varchar(25)   not null check (provider in ('CLOUDFLARE_R2','GOOGLE_CLOUD_STORAGE')),
	bucket        varchar(222)  not null,
	object_key    varchar(1024) not null,
	url           varchar(2048) not null check (url ~ '^https://'),
	visibility    varchar(10)   not null check (visibility in ('PUBLIC','PRIVATE')),
	original_name varchar(255) not null,
	content_type  varchar(127) not null,
	size_bytes    bigint       not null check (size_bytes >= 0),
	sha256        varchar(64)  not null check (sha256 ~ '^[0-9a-f]{64}$'),
	uploaded_by   uuid,        -- FK para "user" em V4
	created_at    timestamptz  not null default now(),
	constraint uq_stored_file_object unique (provider, bucket, object_key)
);

create index ix_stored_file_sha256 on stored_file (sha256);
create index ix_stored_file_uploaded_by on stored_file (uploaded_by);

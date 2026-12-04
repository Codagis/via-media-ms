-- -----------------------------------------------------------------------------------------------------
-- document: documentos (veículo, pessoa, empresa) com verificação automática e revisão manual
-- -----------------------------------------------------------------------------------------------------
create table document (
	id              uuid         primary key,
	owner_type      varchar(15)  not null check (owner_type in ('VEHICLE','USER','ORGANIZATION')),
	owner_id        uuid         not null, -- polimórfico (vehicle, "user" ou organization)
	organization_id uuid         not null references organization (id) on delete cascade,
	kind            varchar(25)  not null check (kind in ('VEHICLE_REGISTRATION','CITIZEN_CARD','COMPANY_CERTIFICATE','MANAGER_ID')),
	front_file_id   uuid         not null references stored_file (id),
	front_url       varchar(2048) not null check (front_url ~ '^https://'),
	back_file_id    uuid         references stored_file (id),
	back_url        varchar(2048) check (back_url ~ '^https://'),
	status          varchar(15)  not null default 'UPLOADED' check (status in ('UPLOADED','VERIFYING','APPROVED','REJECTED','MANUAL_REVIEW')),
	check_provider  varchar(60),
	check_score     numeric(5,2) check (check_score between 0 and 100),
	check_signals   text[],
	checked_at      timestamptz,
	review_note     varchar(500),
	reviewed_by     uuid         references "user" (id),
	reviewed_at     timestamptz,
	created_at      timestamptz  not null default now(),
	updated_at      timestamptz  not null default now(),
	version         bigint       not null default 0
);

create index ix_document_owner on document (owner_type, owner_id, kind);
create index ix_document_organization on document (organization_id);
-- Fila de revisão da Via Media.
create index ix_document_review_queue on document (created_at) where status in ('VERIFYING','MANUAL_REVIEW');

-- Cada referência a um ficheiro guarda o id (integridade) e o link HTTPS do objeto na nuvem, sempre juntos.
alter table document add constraint ck_document_front_link check ((front_file_id is null) = (front_url is null));
alter table document add constraint ck_document_back_link check ((back_file_id is null) = (back_url is null));

-- -----------------------------------------------------------------------------------------------------
-- audit: registo de auditoria encadeado por hash, eventos de negócio, idempotência e tarefas
-- -----------------------------------------------------------------------------------------------------
create table audit_entry (
	id           bigint       generated always as identity primary key,
	occurred_at  timestamptz  not null default now(),
	actor_id     uuid,        -- sem FK: a auditoria sobrevive à pessoa
	actor        varchar(150) not null,
	action       varchar(100) not null,
	resource     varchar(200) not null,
	before_state jsonb,
	after_state  jsonb,
	ip           varchar(45),
	trace_id     varchar(64),
	prev_hash    varchar(64)  not null check (prev_hash ~ '^[0-9a-f]{64}$'),
	hash         varchar(64)  not null unique check (hash ~ '^[0-9a-f]{64}$')
);

create index ix_audit_entry_occurred on audit_entry (occurred_at desc);
create index ix_audit_entry_actor on audit_entry (actor_id, occurred_at desc) where actor_id is not null;
create index ix_audit_entry_resource on audit_entry (resource, occurred_at desc);

-- Só inserções: a base de dados recusa alterar ou apagar entradas de auditoria.
create function audit_entry_append_only() returns trigger
	language plpgsql as
$$
begin
	raise exception 'audit_entry é só de inserção (% recusado)', tg_op using errcode = 'integrity_constraint_violation';
end;
$$;

create trigger trg_audit_entry_append_only
	before update or delete on audit_entry
	for each row execute function audit_entry_append_only();

create trigger trg_audit_entry_no_truncate
	before truncate on audit_entry
	for each statement execute function audit_entry_append_only();

create table domain_event (
	id          uuid          primary key,
	campaign_id uuid          references campaign (id) on delete cascade,
	type        varchar(80)   not null,
	message     varchar(1000) not null,
	payload     jsonb,
	created_at  timestamptz   not null default now()
);

create index ix_domain_event_campaign on domain_event (campaign_id, created_at desc) where campaign_id is not null;
create index ix_domain_event_type on domain_event (type, created_at desc);

create table idempotency_record (
	id              uuid         primary key,
	idempotency_key varchar(100) not null,
	user_id         uuid         not null references "user" (id) on delete cascade,
	request_hash    varchar(64)  not null,
	response_status smallint     not null check (response_status between 100 and 599),
	response_body   jsonb,
	expires_at      timestamptz  not null,
	created_at      timestamptz  not null default now(),
	constraint uq_idempotency_record unique (user_id, idempotency_key)
);

-- Limpeza dos registos expirados.
create index ix_idempotency_record_expires on idempotency_record (expires_at);

create table background_job (
	id             uuid        primary key,
	type           varchar(60) not null,
	status         varchar(10) not null default 'RUNNING' check (status in ('RUNNING','DONE','FAILED')),
	requested_by   uuid        not null references "user" (id),
	created_count  integer     check (created_count >= 0),
	errors         text[],
	result_file_id uuid        references stored_file (id),
	result_url     varchar(2048) check (result_url ~ '^https://'),
	finished_at    timestamptz,
	created_at     timestamptz not null default now(),
	updated_at     timestamptz not null default now(),
	version        bigint      not null default 0,
	constraint ck_background_job_finished check ((status = 'RUNNING') = (finished_at is null))
);

create index ix_background_job_requested_by on background_job (requested_by, created_at desc);

-- Cada referência a um ficheiro guarda o id (integridade) e o link HTTPS do objeto na nuvem, sempre juntos.
alter table background_job add constraint ck_background_job_result_link check ((result_file_id is null) = (result_url is null));

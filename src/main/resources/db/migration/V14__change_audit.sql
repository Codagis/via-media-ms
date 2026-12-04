-- -----------------------------------------------------------------------------------------------------
-- Auditoria automática de todas as tabelas: cada INSERT, UPDATE, DELETE e TRUNCATE fica registado em
-- audit_change_log pela própria base de dados, com quem fez (app.actor_id / app.actor_name, definidos
-- pela aplicação no início de cada transação), o pedido HTTP (app.request_id), o utilizador da base de
-- dados e a transação. Funciona também para SQL nativo e alterações feitas fora da aplicação.
-- -----------------------------------------------------------------------------------------------------
create table audit_change_log (
	id              bigint       generated always as identity primary key,
	occurred_at     timestamptz  not null default now(),
	table_name      varchar(63)  not null,
	operation       varchar(8)   not null check (operation in ('INSERT','UPDATE','DELETE','TRUNCATE')),
	row_id          varchar(64),
	old_data        jsonb,
	new_data        jsonb,
	changed_columns text[],
	actor_id        uuid,        -- sem FK: o histórico sobrevive à pessoa
	actor_name      varchar(150),
	request_id      varchar(64),
	database_user   varchar(63)  not null default session_user,
	transaction_id  bigint       not null default txid_current(),
	constraint ck_audit_change_log_payload check (
		(operation = 'INSERT'   and old_data is null     and new_data is not null) or
		(operation = 'UPDATE'   and old_data is not null and new_data is not null) or
		(operation = 'DELETE'   and old_data is not null and new_data is null) or
		(operation = 'TRUNCATE' and old_data is null     and new_data is null))
);

create index ix_audit_change_log_row on audit_change_log (table_name, row_id, occurred_at desc) where row_id is not null;
create index ix_audit_change_log_actor on audit_change_log (actor_id, occurred_at desc) where actor_id is not null;
create index ix_audit_change_log_request on audit_change_log (request_id) where request_id is not null;
create index ix_audit_change_log_transaction on audit_change_log (transaction_id);
-- BRIN: o registo só cresce por ordem de tempo; índice minúsculo para consultas por intervalo.
create index ix_audit_change_log_occurred on audit_change_log using brin (occurred_at);

create function audit_change_log_append_only() returns trigger
	language plpgsql as
$$
begin
	raise exception 'audit_change_log é só de inserção (% recusado)', tg_op using errcode = 'integrity_constraint_violation';
end;
$$;

create trigger trg_audit_change_log_append_only
	before update or delete on audit_change_log
	for each row execute function audit_change_log_append_only();

create trigger trg_audit_change_log_no_truncate
	before truncate on audit_change_log
	for each statement execute function audit_change_log_append_only();

-- Valor de uma variável de sessão definida pela aplicação; vazio passa a null.
create function audit_setting(setting_name text) returns text
	language sql stable as
$$
	select nullif(current_setting(setting_name, true), '');
$$;

-- Captura a alteração de uma linha. Em UPDATE guarda só as colunas que mudaram (antes e depois) e ignora
-- atualizações que não mudam nada.
create function audit_capture_change() returns trigger
	language plpgsql
	security definer
	set search_path = public, pg_temp as
$$
declare
	old_row jsonb;
	new_row jsonb;
	changed text[];
	actor   text := audit_setting('app.actor_id');
begin
	if actor !~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' then
		actor := null;
	end if;

	if tg_op = 'TRUNCATE' then
		insert into audit_change_log (table_name, operation, actor_id, actor_name, request_id)
		values (tg_table_name, tg_op, actor::uuid, left(audit_setting('app.actor_name'), 150), left(audit_setting('app.request_id'), 64));
		return null;
	end if;

	if tg_op in ('UPDATE', 'DELETE') then
		old_row := to_jsonb(old);
	end if;
	if tg_op in ('INSERT', 'UPDATE') then
		new_row := to_jsonb(new);
	end if;

	if tg_op = 'UPDATE' then
		select array_agg(n.key order by n.key) into changed
		from jsonb_each(new_row) n
		where n.value is distinct from old_row -> n.key;
		if changed is null then
			return null;
		end if;
	end if;

	insert into audit_change_log (table_name, operation, row_id, old_data, new_data, changed_columns, actor_id, actor_name, request_id)
	values (
		tg_table_name,
		tg_op,
		coalesce(new_row ->> 'id', old_row ->> 'id'),
		case when tg_op = 'UPDATE' then (select jsonb_object_agg(key, value) from jsonb_each(old_row) where key = any (changed)) else old_row end,
		case when tg_op = 'UPDATE' then (select jsonb_object_agg(key, value) from jsonb_each(new_row) where key = any (changed)) else new_row end,
		changed,
		actor::uuid,
		left(audit_setting('app.actor_name'), 150),
		left(audit_setting('app.request_id'), 64));
	return null;
end;
$$;

-- Liga a auditoria a todas as tabelas do esquema que ainda não a têm. É idempotente e corre também no
-- callback afterMigrate do Flyway, por isso as tabelas criadas em migrações futuras ficam auditadas sem
-- passos manuais. Só ficam de fora os próprios registos de auditoria e o histórico do Flyway.
create function audit_attach_change_triggers() returns integer
	language plpgsql as
$$
declare
	target   record;
	attached integer := 0;
begin
	for target in
		select c.relname
		from pg_class c
		join pg_namespace n on n.oid = c.relnamespace
		where n.nspname = current_schema()
		  and c.relkind in ('r', 'p')
		  and not c.relispartition
		  and c.relname not in ('audit_change_log', 'audit_entry', 'flyway_schema_history')
		  and not exists (select 1 from pg_trigger t where t.tgrelid = c.oid and t.tgname = 'trg_audit_change')
		order by c.relname
	loop
		execute format('create trigger trg_audit_change after insert or update or delete on %I for each row execute function audit_capture_change()', target.relname);
		execute format('create trigger trg_audit_change_truncate after truncate on %I for each statement execute function audit_capture_change()', target.relname);
		attached := attached + 1;
	end loop;
	return attached;
end;
$$;

select audit_attach_change_triggers();

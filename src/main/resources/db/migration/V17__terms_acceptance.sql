-- -----------------------------------------------------------------------------------------------------
-- terms_acceptance: aceite dos termos de uso e da política de privacidade (versões aceites, data e hora)
-- -----------------------------------------------------------------------------------------------------
create table terms_acceptance (
	id              uuid        primary key,
	user_id         uuid        not null references "user" (id) on delete cascade,
	terms_version   varchar(20) not null check (length(trim(terms_version)) > 0),
	privacy_version varchar(20) not null check (length(trim(privacy_version)) > 0),
	created_at      timestamptz not null default now()
);

create index ix_terms_acceptance_user on terms_acceptance (user_id, created_at);

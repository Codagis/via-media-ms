-- -----------------------------------------------------------------------------------------------------
-- Autenticação (Keycloak): preferência de segundo fator por pessoa. As credenciais (palavra-passe e
-- TOTP) ficam só no Keycloak; aqui fica a escolha da pessoa e quando a mudou.
-- -----------------------------------------------------------------------------------------------------
alter table "user"
	add column mfa_enabled    boolean     not null default false,
	add column mfa_changed_at timestamptz,
	add constraint ck_user_mfa_changed check (not mfa_enabled or mfa_changed_at is not null);

-- Cada pedido autenticado procura a pessoa pelo "sub" do token: a restrição unique já cria o índice.
-- Pesquisa da administração por estado (contas suspensas ou bloqueadas são poucas).
create index ix_user_status on "user" (status, created_at desc) where status <> 'ACTIVE';

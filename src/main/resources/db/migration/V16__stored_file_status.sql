-- -----------------------------------------------------------------------------------------------------
-- Envio de ficheiros em dois passos (RNF-08): o ficheiro é registado como PENDING quando se pede o link
-- assinado e passa a READY quando a API confirma o objeto no armazenamento (formato real, tamanho e SHA-256),
-- na primeira vez que é usado. Os pendentes antigos são apagados pela limpeza agendada (RNF-10).
-- -----------------------------------------------------------------------------------------------------
alter table stored_file add column status varchar(10) not null default 'READY' check (status in ('PENDING','READY'));
alter table stored_file alter column sha256 drop not null;
alter table stored_file add constraint ck_stored_file_ready_digest check (status = 'PENDING' or sha256 is not null);

create index ix_stored_file_pending on stored_file (created_at) where status = 'PENDING';

-- -----------------------------------------------------------------------------------------------------
-- Pagamentos a pagar da agência (T-02.10, PA-05, PA-06): a fatura do plano recebe baixa com o comprovativo da
-- transferência, e as prestações à Via Media e as faturas do plano guardam os lembretes já enviados (antes da data,
-- no dia e em atraso) para não os repetir.
-- -----------------------------------------------------------------------------------------------------
alter table receivable add column overdue_notice_sent_at timestamptz;

alter table plan_charge
	add column proof_file_id          uuid          references stored_file (id),
	add column proof_url              varchar(2048) check (proof_url ~ '^https://'),
	add column reminder_sent_at       timestamptz,
	add column due_notice_sent_at     timestamptz,
	add column overdue_notice_sent_at timestamptz;

alter table plan_charge add constraint ck_plan_charge_proof_link check ((proof_file_id is null) = (proof_url is null));

-- Lembretes das faturas do plano por pagar.
create index ix_plan_charge_open_due on plan_charge (due_on) where status <> 'PAID';

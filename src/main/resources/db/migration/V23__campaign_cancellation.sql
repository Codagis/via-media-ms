-- -----------------------------------------------------------------------------------------------------
-- Painel da campanha (T-02.03): motivo do cancelamento, obrigatório para quem cancela e só em campanhas canceladas.
-- -----------------------------------------------------------------------------------------------------
alter table campaign add column cancel_reason varchar(500);

alter table campaign add constraint ck_campaign_cancel_reason
	check (cancel_reason is null or (status = 'CANCELLED' and length(btrim(cancel_reason)) > 0));

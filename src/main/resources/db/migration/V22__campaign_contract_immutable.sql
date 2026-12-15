-- -----------------------------------------------------------------------------------------------------
-- campaign_contract: os termos publicados (snapshot com hash SHA-256) nunca são alterados. Só desaparecem
-- quando a própria campanha é apagada (retenção).
-- -----------------------------------------------------------------------------------------------------
create function campaign_contract_immutable() returns trigger
	language plpgsql as
$$
begin
	raise exception 'Os termos publicados da campanha não podem ser alterados.' using errcode = 'check_violation';
end;
$$;

create trigger tg_campaign_contract_immutable
	before update on campaign_contract
	for each row execute function campaign_contract_immutable();

-- -----------------------------------------------------------------------------------------------------
-- Dados de referência (os mesmos valores de base do protótipo). Ids fixos para serem estáveis entre ambientes.
-- -----------------------------------------------------------------------------------------------------

-- Planos das empresas de publicidade (preço por carro ativo e por mês).
insert into service_plan (id, name, description, price_per_vehicle) values
	('01930000-0000-7000-8000-000000000101', 'Básico',       'Para lançar campanhas e acompanhar as instalações.', 3.00),
	('01930000-0000-7000-8000-000000000102', 'Profissional', 'Com quilometragem, categorias, confirmações de no-show e pagamentos em lote.', 5.00),
	('01930000-0000-7000-8000-000000000103', 'Completo',     'Tudo, com os pagamentos aos participantes feitos pela Via Media.', 8.00);

insert into service_plan_feature (plan_id, feature) values
	('01930000-0000-7000-8000-000000000101', 'CAMPAIGNS'),
	('01930000-0000-7000-8000-000000000102', 'CAMPAIGNS'),
	('01930000-0000-7000-8000-000000000102', 'KM_TRACKING'),
	('01930000-0000-7000-8000-000000000102', 'CATEGORIES'),
	('01930000-0000-7000-8000-000000000102', 'NO_SHOW'),
	('01930000-0000-7000-8000-000000000102', 'BATCH_PAYMENTS'),
	('01930000-0000-7000-8000-000000000103', 'CAMPAIGNS'),
	('01930000-0000-7000-8000-000000000103', 'KM_TRACKING'),
	('01930000-0000-7000-8000-000000000103', 'MUNICIPAL_LICENSES'),
	('01930000-0000-7000-8000-000000000103', 'BATCH_PAYMENTS'),
	('01930000-0000-7000-8000-000000000103', 'VIA_MEDIA_PAYMENTS'),
	('01930000-0000-7000-8000-000000000103', 'CATEGORIES'),
	('01930000-0000-7000-8000-000000000103', 'INSTALLERS'),
	('01930000-0000-7000-8000-000000000103', 'NO_SHOW');

-- Regras de preço em vigor (orçamento das campanhas).
insert into pricing_rule_set (id, rules, active) values
	('01930000-0000-7000-8000-000000000201', '{
		"basePerMonth": {"STANDARD": 110, "PREMIUM": 150, "GREEN": 135, "PLUS": 160},
		"cityFactor": {"Lisboa": 1.15, "Porto": 1.1, "Setúbal": 1.0, "Braga": 0.95, "Faro": 1.05, "Coimbra": 0.95, "Aveiro": 0.95, "Leiria": 0.9},
		"applicationFactor": {"FRONT_DOORS": 0.5, "REAR_DOORS": 0.5, "FRONT_FENDERS": 0.3, "ROOF": 0.6,
		                      "WINDSHIELD": 0.3, "REAR_WINDOW": 0.4, "INTERIOR": 0.5, "FULL_WRAP": 2.1},
		"sizeFactor": {"S": 0.85, "M": 1, "L": 1.25},
		"durationDiscount": [{"minMonths": 3, "pct": 5}, {"minMonths": 6, "pct": 10}],
		"platformFeePct": 22
	}', true);

-- Cargos de base da equipa da Via Media (podem ser ajustados, não apagados).
insert into team_role (id, name, description, built_in, permissions) values
	('01930000-0000-7000-8000-000000000301', 'Administração',
	 'Tudo: contas, utilizadores, equipa, documentos, pagamentos e decisões.', true,
	 '{"dashboard": "view", "accounts": "manage", "users": "manage", "team": "manage", "documents": "manage", "vehicles": "manage",
	   "campaigns": "view", "payments": "manage", "pricing": "manage", "operation": "view", "problems": "manage", "audit": "view"}'),
	('01930000-0000-7000-8000-000000000302', 'Operações',
	 'Validação de contas e documentos, operação das campanhas e problemas.', true,
	 '{"dashboard": "view", "accounts": "manage", "users": "view", "team": "none", "documents": "manage", "vehicles": "view",
	   "campaigns": "view", "payments": "none", "pricing": "none", "operation": "view", "problems": "manage", "audit": "view"}'),
	('01930000-0000-7000-8000-000000000303', 'Financeiro',
	 'Recibos, lotes de pagamento, valores a receber e taxas de serviço.', true,
	 '{"dashboard": "view", "accounts": "none", "users": "view", "team": "none", "documents": "none", "vehicles": "none",
	   "campaigns": "view", "payments": "manage", "pricing": "manage", "operation": "none", "problems": "view", "audit": "view"}');

-- Modelos das mensagens de alerta ({nome}, {conta}, {motivo} e {prazo} são preenchidos ao enviar).
insert into alert_template (id, kind, body) values
	('01930000-0000-7000-8000-000000000401', 'WARNING',
	 E'Olá {nome},\n\nA conta {conta} não está a cumprir as regras da Via Media: {motivo}.\n\nTem até {prazo} para corrigir. Se a situação se mantiver, a conta pode ser bloqueada.\n\nSe não concorda, pode recorrer desta decisão na plataforma.\n\nEquipa Via Media'),
	('01930000-0000-7000-8000-000000000402', 'BLOCK',
	 E'Olá {nome},\n\nA conta {conta} foi bloqueada: {motivo}.\n\nContinua a poder entrar para ver o histórico e os pagamentos pendentes, que são pagos normalmente. Não pode entrar em campanhas novas.\n\nSe não concorda, pode recorrer desta decisão na plataforma.\n\nEquipa Via Media');

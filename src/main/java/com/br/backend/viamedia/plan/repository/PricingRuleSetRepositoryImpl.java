package com.br.backend.viamedia.plan.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Implementação em SQL nativo das consultas de {@link PricingRuleSetCustomRepository}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Repository
@RequiredArgsConstructor
public class PricingRuleSetRepositoryImpl implements PricingRuleSetCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Optional<String> findActiveRules() {

		MapSqlParameterSource params = new MapSqlParameterSource();

		String sql = """
				SELECT
				    prs.rules::text rules
				FROM pricing_rule_set prs
				WHERE prs.active
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, String.class).stream().findFirst();
	}

}

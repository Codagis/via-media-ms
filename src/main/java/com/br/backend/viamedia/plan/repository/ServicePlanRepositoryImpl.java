package com.br.backend.viamedia.plan.repository;

import com.br.backend.viamedia.plan.dto.PlanFeatureDto;
import com.br.backend.viamedia.plan.dto.ServicePlanDto;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Consultas nativas aos planos de serviço: os que se podem escolher (não arquivados), do mais barato para o mais
 * caro, e as funções de cada um.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Repository
@RequiredArgsConstructor
public class ServicePlanRepositoryImpl implements ServicePlanCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public List<ServicePlanDto> findSelectable() {

		Boolean arquivado = Boolean.FALSE;

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("arquivado", arquivado);

		String sql = """
				SELECT
				    spl.id id,
				    spl.name name,
				    spl.description description,
				    spl.price_per_vehicle pricePerVehicle
				FROM service_plan spl
				WHERE spl.archived = :arquivado
				ORDER BY spl.price_per_vehicle, spl.name
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(ServicePlanDto.class));
	}

	@Override
	public List<PlanFeatureDto> findFeatures(List<UUID> planIds) {

		if (planIds.isEmpty()) {
			return List.of();
		}

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("planIds", planIds);

		String sql = """
				SELECT
				    spf.plan_id planId,
				    spf.feature feature
				FROM service_plan_feature spf
				WHERE spf.plan_id IN (:planIds)
				ORDER BY spf.plan_id, spf.feature
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PlanFeatureDto.class));
	}

	@Override
	public boolean isSelectable(UUID planId) {

		Boolean arquivado = Boolean.FALSE;

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("planId", planId)
				.addValue("arquivado", arquivado);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM service_plan spl
				    WHERE spl.id = :planId
				      AND spl.archived = :arquivado
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

}

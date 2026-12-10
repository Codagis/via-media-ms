package com.br.backend.viamedia.fleet.repository;

import com.br.backend.viamedia.fleet.dto.VehicleRequestRowDto;
import com.br.backend.viamedia.fleet.enums.VehicleRequestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas nativas dos pedidos de inclusão de modelo: a lista de uma conta ou de todas (para a Via Media), mais
 * recentes primeiro, com a conta, quem pediu e as categorias com que o modelo entrou.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Repository
@RequiredArgsConstructor
public class VehicleRequestRepositoryImpl implements VehicleRequestCustomRepository {

	private static final String SELECT_ROWS = """
			SELECT
			    vrq.id id,
			    vrq.organization_id organizationId,
			    org.name organizationName,
			    usr.name requestedByName,
			    vrq.brand brand,
			    vrq.model model,
			    vrq.note note,
			    vrq.status status,
			    COALESCE((
			        SELECT STRING_AGG(vrc.category, ',' ORDER BY vrc.category)
			        FROM vehicle_request_category vrc
			        WHERE vrc.request_id = vrq.id
			    ), '') categories,
			    vrq.resolution resolution,
			    vrq.created_at createdAt,
			    vrq.resolved_at resolvedAt
			FROM vehicle_request vrq
			JOIN organization org ON org.id = vrq.organization_id
			JOIN "user" usr ON usr.id = vrq.requested_by
			""";

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public List<VehicleRequestRowDto> findRows(Optional<UUID> organizationId, Optional<VehicleRequestStatus> status) {

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("organizationId", organizationId.orElse(null));
		params.addValue("status", status.map(VehicleRequestStatus::name).orElse(null));

		String sql = SELECT_ROWS + """
				WHERE (CAST(:organizationId AS uuid) IS NULL OR vrq.organization_id = CAST(:organizationId AS uuid))
				  AND (CAST(:status AS varchar) IS NULL OR vrq.status = CAST(:status AS varchar))
				ORDER BY vrq.created_at DESC
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(VehicleRequestRowDto.class));
	}

	@Override
	public Optional<VehicleRequestRowDto> findRow(UUID requestId) {

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("requestId", requestId);

		String sql = SELECT_ROWS + """
				WHERE vrq.id = :requestId
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(VehicleRequestRowDto.class)).stream().findFirst();
	}

	@Override
	public boolean existsPending(UUID organizationId, String brand, String model) {

		String pendingStatus = "PENDING";

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("organizationId", organizationId);
		params.addValue("brand", brand.strip());
		params.addValue("model", model.strip());
		params.addValue("pendingStatus", pendingStatus);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM vehicle_request vrq
				    WHERE vrq.organization_id = :organizationId
				      AND vrq.status = :pendingStatus
				      AND LOWER(vrq.brand) = LOWER(:brand)
				      AND LOWER(vrq.model) = LOWER(:model)
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

}

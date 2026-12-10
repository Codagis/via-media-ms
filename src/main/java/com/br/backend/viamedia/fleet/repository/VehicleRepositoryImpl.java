package com.br.backend.viamedia.fleet.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Consultas nativas dos veículos: matrícula em uso, dono do veículo e veículos de um modelo ainda sem categorias (à
 * espera de que o modelo entre no catálogo).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Repository
@RequiredArgsConstructor
public class VehicleRepositoryImpl implements VehicleCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public boolean existsByPlate(String plate) {

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("plate", plate);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM vehicle veh
				    WHERE veh.plate = :plate
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

	@Override
	public boolean isOwnedBy(UUID vehicleId, UUID organizationId) {

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("vehicleId", vehicleId);
		params.addValue("organizationId", organizationId);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM vehicle veh
				    WHERE veh.id = :vehicleId
				      AND veh.owner_org_id = :organizationId
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

	@Override
	public List<UUID> findUnclassifiedIds(String brand, String model) {

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("brand", brand.strip());
		params.addValue("model", model.strip());

		String sql = """
				SELECT veh.id
				FROM vehicle veh
				WHERE LOWER(veh.brand) = LOWER(:brand)
				  AND LOWER(veh.model) = LOWER(:model)
				  AND NOT EXISTS (
				      SELECT 1
				      FROM vehicle_category vca
				      WHERE vca.vehicle_id = veh.id
				  )
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class);
	}

}

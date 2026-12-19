package com.br.backend.viamedia.fleet.repository;

import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.fleet.dto.InventoryKmRowDto;
import com.br.backend.viamedia.fleet.dto.InventoryRowDto;
import com.br.backend.viamedia.fleet.enums.VehicleStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas nativas dos veículos: matrícula em uso, dono do veículo, veículos de um modelo ainda sem categorias (à
 * espera de que o modelo entre no catálogo) e os agregados do inventário potencial (contagens e km por zona).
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

	@Override
	public List<InventoryRowDto> findInventory(String district, VehicleCategory category) {

		String veiculoAtivo = VehicleStatus.ACTIVE.name();
		String contaAprovada = "APPROVED";

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("veiculoAtivo", veiculoAtivo);
		params.addValue("contaAprovada", contaAprovada);
		params.addValue("district", district);
		params.addValue("category", Optional.ofNullable(category).map(VehicleCategory::name).orElse(null));

		String sql = """
				SELECT
				    veh.district,
				    veh.municipality,
				    vca.category,
				    COUNT(*) count
				FROM vehicle veh
				JOIN vehicle_category vca ON vca.vehicle_id = veh.id
				JOIN organization org ON org.id = veh.owner_org_id
				WHERE veh.status = :veiculoAtivo
				  AND org.approval = :contaAprovada
				  AND (CAST(:district AS varchar) IS NULL OR veh.district = CAST(:district AS varchar))
				  AND (CAST(:category AS varchar) IS NULL OR vca.category = CAST(:category AS varchar))
				GROUP BY veh.district, veh.municipality, vca.category
				ORDER BY veh.district, veh.municipality, vca.category
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(InventoryRowDto.class));
	}

	@Override
	public List<InventoryKmRowDto> findKmByZone() {

		int semKm = 0;

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("semKm", semKm);

		String sql = """
				SELECT
				    veh.district,
				    veh.municipality,
				    cve.category,
				    SUM(kmt.km) km,
				    COUNT(*) participations
				FROM (
				    SELECT kmd.campaign_vehicle_id, SUM(kmd.km) km
				    FROM campaign_vehicle_km_daily kmd
				    GROUP BY kmd.campaign_vehicle_id
				    HAVING SUM(kmd.km) > :semKm
				) kmt
				JOIN campaign_vehicle cve ON cve.id = kmt.campaign_vehicle_id
				JOIN vehicle veh ON veh.id = cve.vehicle_id
				GROUP BY veh.district, veh.municipality, cve.category
				ORDER BY veh.district, veh.municipality, cve.category
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(InventoryKmRowDto.class));
	}

}

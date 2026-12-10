package com.br.backend.viamedia.fleet.repository;

import com.br.backend.viamedia.fleet.dto.CatalogModelRowDto;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consulta nativa do catálogo: os modelos por marca e modelo, com as categorias da Uber agregadas. A procura de um
 * modelo ignora maiúsculas e espaços nas pontas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Repository
@RequiredArgsConstructor
public class CatalogModelRepositoryImpl implements CatalogModelCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public List<CatalogModelRowDto> findAllOrdered() {

		MapSqlParameterSource params = new MapSqlParameterSource();

		String sql = """
				SELECT
				    vcm.brand brand,
				    vcm.model model,
				    COALESCE(STRING_AGG(vmc.category, ',' ORDER BY vmc.category), '') categories
				FROM vehicle_catalog_model vcm
				LEFT JOIN vehicle_catalog_model_category vmc ON vmc.model_id = vcm.id
				GROUP BY vcm.id, vcm.brand, vcm.model
				ORDER BY LOWER(vcm.brand), LOWER(vcm.model)
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(CatalogModelRowDto.class));
	}

	@Override
	public Optional<CatalogModelRowDto> findModel(String brand, String model) {

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("brand", brand.strip());
		params.addValue("model", model.strip());

		String sql = """
				SELECT
				    vcm.brand brand,
				    vcm.model model,
				    COALESCE(STRING_AGG(vmc.category, ',' ORDER BY vmc.category), '') categories
				FROM vehicle_catalog_model vcm
				LEFT JOIN vehicle_catalog_model_category vmc ON vmc.model_id = vcm.id
				WHERE LOWER(vcm.brand) = LOWER(:brand)
				  AND LOWER(vcm.model) = LOWER(:model)
				GROUP BY vcm.id, vcm.brand, vcm.model
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(CatalogModelRowDto.class)).stream().findFirst();
	}

	@Override
	public Optional<UUID> findIdByName(String brand, String model) {

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("brand", brand.strip());
		params.addValue("model", model.strip());

		String sql = """
				SELECT vcm.id
				FROM vehicle_catalog_model vcm
				WHERE LOWER(vcm.brand) = LOWER(:brand)
				  AND LOWER(vcm.model) = LOWER(:model)
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class).stream().findFirst();
	}

}

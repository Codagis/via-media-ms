package com.br.backend.viamedia.locality.repository;

import com.br.backend.viamedia.locality.dto.MunicipalityRowDto;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Consulta nativa de todos os concelhos com o seu distrito, na ordem das listas (distrito e depois concelho).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Repository
@RequiredArgsConstructor
public class DistrictRepositoryImpl implements DistrictCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public List<MunicipalityRowDto> findMunicipalities() {

		MapSqlParameterSource params = new MapSqlParameterSource();

		String sql = """
				SELECT
				    dis.name district,
				    mun.name municipality
				FROM municipality mun
				JOIN district dis ON dis.id = mun.district_id
				ORDER BY dis.position, mun.position
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(MunicipalityRowDto.class));
	}

	@Override
	public boolean existsMunicipality(String district, String municipality) {

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("district", district.strip());
		params.addValue("municipality", municipality.strip());

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM municipality mun
				    JOIN district dis ON dis.id = mun.district_id
				    WHERE dis.name = :district
				      AND mun.name = :municipality
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

}

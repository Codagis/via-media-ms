package com.br.backend.viamedia.locality.repository;

import com.br.backend.viamedia.locality.dto.PhoneCodeDto;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Consulta nativa dos indicativos de telefone, na ordem das listas (Portugal primeiro).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Repository
@RequiredArgsConstructor
public class PhoneCountryCodeRepositoryImpl implements PhoneCountryCodeCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public List<PhoneCodeDto> findOrdered() {

		MapSqlParameterSource params = new MapSqlParameterSource();

		String sql = """
				SELECT
				    pcc.dial_code dialCode,
				    pcc.iso_code isoCode,
				    pcc.country country
				FROM phone_country_code pcc
				ORDER BY pcc.position
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PhoneCodeDto.class));
	}

}

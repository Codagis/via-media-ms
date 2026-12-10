package com.br.backend.viamedia.fleet.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Consulta nativa do link de convite de uma frota pelo resumo SHA-256 do token (o token nunca é guardado).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Repository
@RequiredArgsConstructor
public class FleetInvitationRepositoryImpl implements FleetInvitationCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Optional<UUID> findIdByTokenHash(String tokenHash) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("tokenHash", tokenHash);

		String sql = """
				SELECT fin.id
				FROM fleet_invitation fin
				WHERE fin.token_hash = :tokenHash
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class).stream().findFirst();
	}

}

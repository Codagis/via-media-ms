package com.br.backend.viamedia.identity.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Consulta nativa do convite de ativação pelo resumo SHA-256 do token (o token nunca é guardado).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Repository
@RequiredArgsConstructor
public class AccountInviteRepositoryImpl implements AccountInviteCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Optional<UUID> findIdByTokenHash(String tokenHash) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("tokenHash", tokenHash);

		String sql = """
				SELECT aci.id
				FROM account_invite aci
				WHERE aci.token_hash = :tokenHash
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class).stream().findFirst();
	}

}

package com.br.backend.viamedia.identity.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * Consulta nativa: se a pessoa já aceitou estas versões dos termos de uso e da política de privacidade.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Repository
@RequiredArgsConstructor
public class TermsAcceptanceRepositoryImpl implements TermsAcceptanceCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public boolean hasAccepted(UUID userId, String termsVersion, String privacyVersion) {

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("userId", userId);
		params.addValue("termsVersion", termsVersion);
		params.addValue("privacyVersion", privacyVersion);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM terms_acceptance tac
				    WHERE tac.user_id = :userId
				      AND tac.terms_version = :termsVersion
				      AND tac.privacy_version = :privacyVersion
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

}

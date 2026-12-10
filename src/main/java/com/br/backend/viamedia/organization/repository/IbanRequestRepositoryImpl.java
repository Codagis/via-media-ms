package com.br.backend.viamedia.organization.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Consulta nativa do pedido de IBAN da conta que ainda espera o comprovativo bancário.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Repository
@RequiredArgsConstructor
public class IbanRequestRepositoryImpl implements IbanRequestCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Optional<UUID> findIdAwaitingProof(UUID organizationId) {

		String pendingStatus = "PENDING";

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("organizationId", organizationId);
		params.addValue("pendingStatus", pendingStatus);

		String sql = """
				SELECT ibr.id
				FROM iban_request ibr
				WHERE ibr.organization_id = :organizationId
				  AND ibr.status = :pendingStatus
				  AND ibr.proof_file_id IS NULL
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class).stream().findFirst();
	}

}

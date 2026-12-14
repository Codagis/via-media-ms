package com.br.backend.viamedia.organization.repository;

import com.br.backend.viamedia.organization.dto.IbanRequestDto;
import com.br.backend.viamedia.organization.enums.IbanRequestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Consultas nativas dos pedidos de IBAN: o que ainda espera o comprovativo bancário, o mais recente da conta e se
 * há algum por decidir.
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

	@Override
	public Optional<IbanRequestDto> findLatest(UUID organizationId) {

		Integer letrasPais = 2;
		String mascaraIban = "•••• ";
		Integer algarismosVisiveis = 4;
		Integer apenasMaisRecente = 1;

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("organizationId", organizationId);
		params.addValue("letrasPais", letrasPais);
		params.addValue("mascaraIban", mascaraIban);
		params.addValue("algarismosVisiveis", algarismosVisiveis);
		params.addValue("apenasMaisRecente", apenasMaisRecente);

		String sql = """
				SELECT
				    ibr.id id,
				    CONCAT(LEFT(ibr.iban, :letrasPais), :mascaraIban, RIGHT(ibr.iban, :algarismosVisiveis)) iban,
				    ibr.status status,
				    ibr.note note,
				    ibr.proof_file_id IS NOT NULL proofSent,
				    ibr.created_at requestedAt
				FROM iban_request ibr
				WHERE ibr.organization_id = :organizationId
				ORDER BY ibr.created_at DESC
				LIMIT :apenasMaisRecente
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(IbanRequestDto.class)).stream().findFirst();
	}

	@Override
	public boolean existsPending(UUID organizationId) {

		String pedidoPendente = IbanRequestStatus.PENDING.name();

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("organizationId", organizationId);
		params.addValue("pedidoPendente", pedidoPendente);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM iban_request ibr
				    WHERE ibr.organization_id = :organizationId
				      AND ibr.status = :pedidoPendente
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

}

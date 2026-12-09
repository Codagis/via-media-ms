package com.br.backend.viamedia.organization.repository;

import com.br.backend.viamedia.organization.dto.OrganizationSummaryDto;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura das contas em SQL nativo com {@link NamedParameterJdbcTemplate}. Cada coluna tem
 * um alias com o nome da propriedade do DTO, que o {@link BeanPropertyRowMapper} preenche. Os valores
 * fixos das consultas são variáveis do próprio método, passadas como parâmetros.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Repository
@RequiredArgsConstructor
public class OrganizationRepositoryImpl implements OrganizationCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Optional<OrganizationSummaryDto> findSummary(UUID organizationId) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("organizationId", organizationId);

		String sql = """
				SELECT
				    org.id id,
				    org.type type,
				    org.name name,
				    org.nif taxNumber,
				    org.email email,
				    org.approval approval,
				    org.created_at createdAt
				FROM organization org
				WHERE org.id = :organizationId
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(OrganizationSummaryDto.class)).stream().findFirst();
	}

	@Override
	public Optional<UUID> findPlatformId() {

		String tipoOrganizacaoPlataforma = OrganizationType.PLATFORM.name();
		Integer apenasPlataformaMaisAntiga = 1;

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("tipoOrganizacaoPlataforma", tipoOrganizacaoPlataforma)
				.addValue("apenasPlataformaMaisAntiga", apenasPlataformaMaisAntiga);

		String sql = """
				SELECT org.id
				FROM organization org
				WHERE org.type = :tipoOrganizacaoPlataforma
				ORDER BY org.created_at
				LIMIT :apenasPlataformaMaisAntiga
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class).stream().findFirst();
	}

	@Override
	public boolean existsTaxNumber(OrganizationType type, String taxNumber) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("tipoOrganizacao", type.name())
				.addValue("nif", taxNumber);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM organization org
				    WHERE org.type = :tipoOrganizacao
				      AND org.nif = :nif
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

	@Override
	public boolean existsCompanyEmail(String email) {

		String tipoOrganizacaoAnunciante = OrganizationType.ADVERTISER.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("tipoOrganizacaoAnunciante", tipoOrganizacaoAnunciante)
				.addValue("email", email);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM organization org
				    WHERE org.type <> :tipoOrganizacaoAnunciante
				      AND lower(org.email) = lower(:email)
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

}

package com.br.backend.viamedia.campaign.repository;

import com.br.backend.viamedia.campaign.dto.ContractRowDto;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Implementação em SQL nativo das consultas de {@link CampaignCustomRepository}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Repository
@RequiredArgsConstructor
public class CampaignRepositoryImpl implements CampaignCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Optional<ContractRowDto> findLatestContract(UUID campaignId) {

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("campaignId", campaignId);

		String sql = """
				SELECT
				    cct.contract_version contractVersion,
				    cct.terms::text terms,
				    cct.sha256 sha256,
				    cct.created_at createdAt
				FROM campaign_contract cct
				WHERE cct.campaign_id = :campaignId
				ORDER BY cct.contract_version DESC
				LIMIT 1
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(ContractRowDto.class)).stream().findFirst();
	}

}

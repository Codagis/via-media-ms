package com.br.backend.viamedia.campaign.repository;

import com.br.backend.viamedia.campaign.dto.CampaignListFilter;
import com.br.backend.viamedia.campaign.dto.CampaignSummaryDto;
import com.br.backend.viamedia.campaign.dto.ContractRowDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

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

	@Override
	public Page<CampaignSummaryDto> findByAgency(UUID agencyOrgId, CampaignListFilter filter, Pageable pageable) {

		String separadorEstados = ",";
		String caractereEscapeLike = "\\";
		String estadosFiltrados = Optional.of(filter.statuses())
				.filter(estados -> !estados.isEmpty())
				.map(estados -> estados.stream().map(Enum::name).sorted().collect(Collectors.joining(separadorEstados)))
				.orElse(null);
		String padraoTituloOuMarca = padraoContem(filter.text(), caractereEscapeLike);
		int quantidadeMaxima = pageable.getPageSize();
		long linhasIgnoradas = pageable.getOffset();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("agenciaId", agencyOrgId)
				.addValue("estadosFiltrados", estadosFiltrados, Types.VARCHAR)
				.addValue("separadorEstados", separadorEstados)
				.addValue("marcaId", filter.advertiserOrgId(), Types.OTHER)
				.addValue("inicioPeriodo", filter.from(), Types.DATE)
				.addValue("fimPeriodo", filter.to(), Types.DATE)
				.addValue("padraoTituloOuMarca", padraoTituloOuMarca, Types.VARCHAR)
				.addValue("caractereEscapeLike", caractereEscapeLike)
				.addValue("quantidadeMaxima", quantidadeMaxima)
				.addValue("linhasIgnoradas", linhasIgnoradas);

		String filtros = """
				FROM campaign cmp
				WHERE cmp.agency_org_id = :agenciaId
				  AND (CAST(:estadosFiltrados AS varchar) IS NULL OR cmp.status = ANY(STRING_TO_ARRAY(:estadosFiltrados, :separadorEstados)))
				  AND (CAST(:marcaId AS uuid) IS NULL OR cmp.advertiser_org_id = :marcaId)
				  AND (CAST(:inicioPeriodo AS date) IS NULL OR cmp.ends_on >= :inicioPeriodo)
				  AND (CAST(:fimPeriodo AS date) IS NULL OR cmp.starts_on <= :fimPeriodo)
				  AND (
				      CAST(:padraoTituloOuMarca AS varchar) IS NULL
				      OR cmp.title ILIKE :padraoTituloOuMarca ESCAPE :caractereEscapeLike
				      OR cmp.advertiser_name ILIKE :padraoTituloOuMarca ESCAPE :caractereEscapeLike
				  )
				""";

		String sql = """
				SELECT
				    cmp.id id,
				    cmp.advertiser_org_id advertiserOrgId,
				    cmp.advertiser_name advertiserName,
				    cmp.title title,
				    cmp.logo_url logoUrl,
				    cmp.brand_color brandColor,
				    cmp.starts_on startsOn,
				    cmp.ends_on endsOn,
				    cmp.status status,
				    cmp.vehicles_required vehiclesRequired,
				    cmp.vehicles_confirmed vehiclesConfirmed,
				    cmp.monthly_amount monthlyAmount,
				    cmp.created_at createdAt,
				    cmp.published_at publishedAt
				%s
				ORDER BY cmp.created_at DESC, cmp.id
				LIMIT :quantidadeMaxima OFFSET :linhasIgnoradas
				""".formatted(filtros);

		String sqlTotal = """
				SELECT COUNT(*)
				%s
				""".formatted(filtros);

		List<CampaignSummaryDto> pagina = namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(CampaignSummaryDto.class));
		Long total = namedParameterJdbcTemplate.queryForObject(sqlTotal, params, Long.class);
		return new PageImpl<>(pagina, pageable, total);
	}

	private static String padraoContem(String texto, String caractereEscapeLike) {
		return Optional.ofNullable(texto)
				.map(String::strip)
				.filter(limpo -> !limpo.isEmpty())
				.map(limpo -> limpo.replace(caractereEscapeLike, caractereEscapeLike + caractereEscapeLike)
						.replace("%", caractereEscapeLike + "%")
						.replace("_", caractereEscapeLike + "_"))
				.map(escapado -> "%" + escapado + "%")
				.orElse(null);
	}

}

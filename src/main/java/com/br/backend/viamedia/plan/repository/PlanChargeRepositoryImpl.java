package com.br.backend.viamedia.plan.repository;

import com.br.backend.viamedia.plan.dto.PlanChargeDto;
import com.br.backend.viamedia.plan.enums.PlanChargeStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas das faturas do plano em SQL nativo com {@link NamedParameterJdbcTemplate}. Uma fatura de outra agência
 * nunca aparece.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Repository
@RequiredArgsConstructor
public class PlanChargeRepositoryImpl implements PlanChargeCustomRepository {

	private static final String FATURAS = """
			SELECT
			    pch.id id,
			    pch.campaign_id campaign_id,
			    cmp.title campaign_title,
			    pch.plan_name plan_name,
			    pch.installment installment,
			    pch.vehicles vehicles,
			    pch.months months,
			    pch.price_per_vehicle price_per_vehicle,
			    pch.amount amount,
			    pch.due_on due_on,
			    pch.status status,
			    pch.status <> :estadoPago AND pch.due_on < :hoje overdue,
			    pch.paid_at paid_at,
			    pch.proof_file_id proof_file_id,
			    prf.original_name proof_name,
			    pch.agency_org_id agency_org_id,
			    pch.reminder_sent_at reminder_sent_at,
			    pch.due_notice_sent_at due_notice_sent_at,
			    pch.overdue_notice_sent_at overdue_notice_sent_at
			FROM plan_charge pch
			INNER JOIN campaign cmp ON cmp.id = pch.campaign_id
			LEFT JOIN stored_file prf ON prf.id = pch.proof_file_id
			WHERE (CAST(:agenciaId AS uuid) IS NULL OR pch.agency_org_id = :agenciaId)
			  AND (CAST(:faturaId AS uuid) IS NULL OR pch.id = :faturaId)
			  AND (CAST(:limite AS date) IS NULL OR (pch.status <> :estadoPago AND pch.due_on <= :limite))
			ORDER BY pch.status = :estadoPago, pch.due_on, cmp.title, pch.installment
			""";

	private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public List<PlanChargeDto> findForAgency(UUID agencyOrgId) {
		return query(agencyOrgId, null, null);
	}

	@Override
	public Optional<PlanChargeDto> findForAgency(UUID agencyOrgId, UUID chargeId) {
		return query(agencyOrgId, chargeId, null).stream().findFirst();
	}

	@Override
	public List<PlanChargeDto> findOpenDueBy(LocalDate limit) {
		return query(null, null, limit);
	}

	@Override
	public boolean existsForCampaign(UUID campaignId) {
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("campanhaId", campaignId);

		String sql = """
				SELECT EXISTS (SELECT 1 FROM plan_charge pch WHERE pch.campaign_id = :campanhaId)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

	private List<PlanChargeDto> query(UUID agencyOrgId, UUID chargeId, LocalDate limit) {
		String estadoPago = PlanChargeStatus.PAID.name();
		LocalDate hoje = LocalDate.now(LISBON);

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("agenciaId", agencyOrgId, Types.OTHER)
				.addValue("faturaId", chargeId, Types.OTHER)
				.addValue("limite", limit, Types.DATE)
				.addValue("estadoPago", estadoPago)
				.addValue("hoje", hoje);

		return namedParameterJdbcTemplate.query(FATURAS, params, new BeanPropertyRowMapper<>(PlanChargeDto.class));
	}

}

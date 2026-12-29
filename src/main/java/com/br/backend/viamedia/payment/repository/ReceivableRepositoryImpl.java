package com.br.backend.viamedia.payment.repository;

import com.br.backend.viamedia.campaign.enums.CampaignStatus;
import com.br.backend.viamedia.campaign.enums.CampaignVehicleStatus;
import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.payment.dto.BillableCampaignRowDto;
import com.br.backend.viamedia.payment.dto.BillableVehicleRowDto;
import com.br.backend.viamedia.payment.dto.PaymentCampaignDto;
import com.br.backend.viamedia.payment.dto.ReceivableDto;
import com.br.backend.viamedia.payment.enums.PayoutStatus;
import com.br.backend.viamedia.payment.enums.ReceivableLeg;
import com.br.backend.viamedia.payment.enums.ReceivableStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Consultas dos pagamentos entre empresas em SQL nativo com {@link NamedParameterJdbcTemplate}. Só devolve pagamentos
 * das campanhas da agência indicada, por isso um pagamento de outra conta nunca aparece. Um pagamento por pagar de uma
 * campanha cancelada deixa de contar: não aparece na lista nem passa a em atraso (os já pagos ficam como histórico).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Repository
@RequiredArgsConstructor
public class ReceivableRepositoryImpl implements ReceivableCustomRepository {

	private static final String PAGAMENTOS_DA_AGENCIA = """
			SELECT
			    rcv.id id,
			    rcv.campaign_id campaign_id,
			    cmp.title campaign_title,
			    rcv.leg leg,
			    rcv.installment installment,
			    COALESCE(pag.name, cmp.advertiser_name) from_name,
			    COALESCE(rec.name, :nomeViaMedia) to_name,
			    rcv.to_iban to_iban,
			    rcv.amount amount,
			    rcv.due_on due_on,
			    rcv.status status,
			    rcv.paid_at paid_at,
			    prf.original_name proof_name,
			    rcv.declared_paid_at declared_paid_at,
			    dpf.original_name declared_proof_name,
			    rcv.exported_at exported_at,
			    rcv.reminder_sent_at reminder_sent_at,
			    rcv.due_notice_sent_at due_notice_sent_at,
			    rcv.from_org_id from_org_id,
			    rcv.overdue_notice_sent_at overdue_notice_sent_at
			FROM receivable rcv
			INNER JOIN campaign cmp ON cmp.id = rcv.campaign_id
			LEFT JOIN organization pag ON pag.id = rcv.from_org_id
			LEFT JOIN organization rec ON rec.id = rcv.to_org_id
			LEFT JOIN stored_file prf ON prf.id = rcv.proof_file_id
			LEFT JOIN stored_file dpf ON dpf.id = rcv.declared_proof_file_id
			WHERE (CAST(:agenciaId AS uuid) IS NULL OR cmp.agency_org_id = :agenciaId)
			  AND rcv.leg = :perna
			  AND (CAST(:pagamentoId AS uuid) IS NULL OR rcv.id = :pagamentoId)
			  AND (CAST(:limite AS date) IS NULL OR (rcv.status <> :estadoPago AND rcv.due_on <= :limite))
			  AND (cmp.status <> :estadoCancelada OR rcv.status = :estadoPago)
			ORDER BY rcv.status = :estadoPago, rcv.due_on, cmp.title, rcv.installment
			""";

	private static final List<String> ESTADOS_PAGAVEIS = Stream.of(CampaignVehicleStatus.INSTALLED, CampaignVehicleStatus.ACTIVE,
			CampaignVehicleStatus.REMOVED, CampaignVehicleStatus.COMPLETED, CampaignVehicleStatus.INCIDENT).map(Enum::name).toList();

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public List<ReceivableDto> findForAgency(UUID agencyOrgId, ReceivableLeg leg) {
		return query(agencyOrgId, leg, null);
	}

	@Override
	public Optional<ReceivableDto> findForAgency(UUID agencyOrgId, ReceivableLeg leg, UUID receivableId) {
		return query(agencyOrgId, leg, receivableId).stream().findFirst();
	}

	@Override
	public List<PaymentCampaignDto> findPaymentCampaigns(UUID agencyOrgId) {
		String nomeViaMedia = "Via Media";
		String pernaMarcaAgencia = ReceivableLeg.BRAND_TO_AGENCY.name();
		String estadoPago = ReceivableStatus.PAID.name();
		String pagaViaMedia = PaymentResponsibility.VIA_MEDIA.name();
		String pernaAgenciaViaMedia = ReceivableLeg.AGENCY_TO_PLATFORM.name();
		String estadoConcluida = CampaignStatus.COMPLETED.name();
		List<String> recibosEncerrados = List.of(PayoutStatus.PAID.name(), PayoutStatus.REJECTED.name());
		List<String> estadosSemPagamentos = List.of(CampaignStatus.DRAFT.name(), CampaignStatus.CANCELLED.name());

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("agenciaId", agencyOrgId)
				.addValue("pernaAgenciaViaMedia", pernaAgenciaViaMedia)
				.addValue("estadoConcluida", estadoConcluida)
				.addValue("recibosEncerrados", recibosEncerrados)
				.addValue("nomeViaMedia", nomeViaMedia)
				.addValue("pernaMarcaAgencia", pernaMarcaAgencia)
				.addValue("estadoPago", estadoPago)
				.addValue("pagaViaMedia", pagaViaMedia)
				.addValue("estadosSemPagamentos", estadosSemPagamentos);

		String sql = """
				SELECT
				    cmp.id campaign_id,
				    cmp.title title,
				    EXISTS (SELECT 1 FROM receivable rcv WHERE rcv.campaign_id = cmp.id AND rcv.leg = :pernaMarcaAgencia)
				      AND NOT EXISTS (SELECT 1 FROM receivable rcv
				                      WHERE rcv.campaign_id = cmp.id AND rcv.leg = :pernaMarcaAgencia AND rcv.status <> :estadoPago) receive_done,
				    CASE WHEN cmp.payment_by = :pagaViaMedia THEN
				        EXISTS (SELECT 1 FROM receivable rcv WHERE rcv.campaign_id = cmp.id AND rcv.leg = :pernaAgenciaViaMedia)
				        AND NOT EXISTS (SELECT 1 FROM receivable rcv
				                        WHERE rcv.campaign_id = cmp.id AND rcv.leg = :pernaAgenciaViaMedia AND rcv.status <> :estadoPago)
				    ELSE
				        cmp.status = :estadoConcluida
				        AND EXISTS (SELECT 1 FROM payout_request por WHERE por.campaign_id = cmp.id)
				        AND NOT EXISTS (SELECT 1 FROM payout_request por WHERE por.campaign_id = cmp.id AND por.status NOT IN (:recibosEncerrados))
				    END pay_done,
				    cmp.payment_by payment_by,
				    CASE WHEN cmp.payment_by = :pagaViaMedia THEN :nomeViaMedia ELSE org.name END payer_name,
				    org.name agency_name
				FROM campaign cmp
				INNER JOIN organization org ON org.id = cmp.agency_org_id
				WHERE cmp.agency_org_id = :agenciaId
				  AND cmp.status NOT IN (:estadosSemPagamentos)
				ORDER BY cmp.starts_on DESC, cmp.title
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PaymentCampaignDto.class));
	}

	@Override
	public List<UUID> findBrandUserIds(UUID receivableId) {
		String papelMarca = UserRole.ADVERTISER_USER.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("pagamentoId", receivableId)
				.addValue("papelMarca", papelMarca);

		String sql = """
				SELECT usr.id
				FROM receivable rcv
				INNER JOIN "user" usr ON usr.organization_id = rcv.from_org_id
				WHERE rcv.id = :pagamentoId
				  AND EXISTS (SELECT 1 FROM user_role rol WHERE rol.user_id = usr.id AND rol.role = :papelMarca)
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class);
	}

	@Override
	public List<UUID> findDueToOverdue(LocalDate today) {
		String estadoPorPagar = ReceivableStatus.PENDING.name();
		String estadoCancelada = CampaignStatus.CANCELLED.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("hoje", today)
				.addValue("estadoPorPagar", estadoPorPagar)
				.addValue("estadoCancelada", estadoCancelada);

		String sql = """
				SELECT rcv.id
				FROM receivable rcv
				INNER JOIN campaign cmp ON cmp.id = rcv.campaign_id
				WHERE rcv.status = :estadoPorPagar
				  AND cmp.status <> :estadoCancelada
				  AND rcv.due_on < :hoje
				  AND rcv.amount > 0
				  AND rcv.declared_paid_at IS NULL
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class);
	}

	@Override
	public List<BillableCampaignRowDto> findCampaignsToBill() {
		String pagaViaMedia = PaymentResponsibility.VIA_MEDIA.name();
		String pernaAgenciaViaMedia = ReceivableLeg.AGENCY_TO_PLATFORM.name();
		List<String> estadosCobraveis = Stream.of(CampaignStatus.ACTIVE, CampaignStatus.REMOVING, CampaignStatus.COMPLETED).map(Enum::name).toList();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("pagaViaMedia", pagaViaMedia)
				.addValue("pernaAgenciaViaMedia", pernaAgenciaViaMedia)
				.addValue("estadosCobraveis", estadosCobraveis);

		String sql = """
				SELECT
				    cmp.id campaign_id,
				    cmp.title title,
				    cmp.payment_by payment_by,
				    cmp.agency_org_id agency_org_id,
				    cmp.payment_plan_kind payment_plan_kind,
				    cmp.payment_date payment_date,
				    cmp.payment_day payment_day,
				    cmp.starts_on starts_on,
				    cmp.ends_on ends_on,
				    cmp.monthly_amount monthly_amount,
				    cmp.amount_per_vehicle amount_per_vehicle,
				    cmp.plan_name plan_name,
				    cmp.plan_fee_per_vehicle plan_fee_per_vehicle,
				    cmp.platform_billed platform_billed,
				    cmp.plan_billed plan_billed
				FROM (
				    SELECT
				        cpn.*,
				        EXISTS (SELECT 1 FROM receivable rcv WHERE rcv.campaign_id = cpn.id AND rcv.leg = :pernaAgenciaViaMedia) platform_billed,
				        EXISTS (SELECT 1 FROM plan_charge pch WHERE pch.campaign_id = cpn.id) plan_billed
				    FROM campaign cpn
				    WHERE cpn.status IN (:estadosCobraveis)
				) cmp
				WHERE (cmp.payment_by = :pagaViaMedia AND NOT cmp.platform_billed)
				   OR (cmp.plan_name IS NOT NULL AND cmp.plan_fee_per_vehicle IS NOT NULL AND NOT cmp.plan_billed)
				ORDER BY cmp.starts_on, cmp.id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(BillableCampaignRowDto.class));
	}

	@Override
	public List<BillableVehicleRowDto> findBillableVehicles(UUID campaignId) {
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("estadosPagaveis", ESTADOS_PAGAVEIS);

		String sql = """
				SELECT
				    cvh.organization_id organization_id,
				    org.type type,
				    org.vat_regime vat_regime,
				    COUNT(cvh.id) vehicles
				FROM campaign_vehicle cvh
				INNER JOIN organization org ON org.id = cvh.organization_id
				WHERE cvh.campaign_id = :campanhaId
				  AND cvh.status IN (:estadosPagaveis)
				GROUP BY cvh.organization_id, org.type, org.vat_regime
				ORDER BY cvh.organization_id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(BillableVehicleRowDto.class));
	}

	@Override
	public boolean isPlatformInstallmentPaid(UUID campaignId, int installment) {
		String pernaAgenciaViaMedia = ReceivableLeg.AGENCY_TO_PLATFORM.name();
		String estadoPago = ReceivableStatus.PAID.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("prestacao", installment)
				.addValue("pernaAgenciaViaMedia", pernaAgenciaViaMedia)
				.addValue("estadoPago", estadoPago);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM receivable rcv
				    WHERE rcv.campaign_id = :campanhaId
				      AND rcv.leg = :pernaAgenciaViaMedia
				      AND rcv.installment = :prestacao
				      AND rcv.status = :estadoPago)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

	@Override
	public List<ReceivableDto> findOpenPlatformInstallmentsDueBy(LocalDate limit) {
		return query(null, ReceivableLeg.AGENCY_TO_PLATFORM, null, limit);
	}

	@Override
	public List<UUID> findAgencyAdminIds(UUID agencyOrgId) {
		String papelAdministrador = UserRole.AGENCY_ADMIN.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("agenciaId", agencyOrgId)
				.addValue("papelAdministrador", papelAdministrador);

		String sql = """
				SELECT DISTINCT usr.id
				FROM "user" usr
				INNER JOIN user_role rol ON rol.user_id = usr.id
				WHERE usr.organization_id = :agenciaId
				  AND rol.role = :papelAdministrador
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class);
	}

	private List<ReceivableDto> query(UUID agencyOrgId, ReceivableLeg leg, UUID receivableId) {
		return query(agencyOrgId, leg, receivableId, null);
	}

	private List<ReceivableDto> query(UUID agencyOrgId, ReceivableLeg leg, UUID receivableId, LocalDate limit) {
		String nomeViaMedia = "Via Media";
		String estadoPago = ReceivableStatus.PAID.name();
		String estadoCancelada = CampaignStatus.CANCELLED.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("agenciaId", agencyOrgId, Types.OTHER)
				.addValue("perna", leg.name())
				.addValue("pagamentoId", receivableId, Types.OTHER)
				.addValue("limite", limit, Types.DATE)
				.addValue("nomeViaMedia", nomeViaMedia)
				.addValue("estadoPago", estadoPago)
				.addValue("estadoCancelada", estadoCancelada);

		return namedParameterJdbcTemplate.query(PAGAMENTOS_DA_AGENCIA, params, new BeanPropertyRowMapper<>(ReceivableDto.class));
	}

}

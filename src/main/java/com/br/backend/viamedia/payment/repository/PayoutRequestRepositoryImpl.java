package com.br.backend.viamedia.payment.repository;

import com.br.backend.viamedia.campaign.enums.CampaignStatus;
import com.br.backend.viamedia.campaign.enums.CampaignVehicleStatus;
import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.payment.dto.BeneficiaryRowDto;
import com.br.backend.viamedia.payment.dto.DirectBeneficiaryRowDto;
import com.br.backend.viamedia.payment.dto.PayoutCampaignRowDto;
import com.br.backend.viamedia.payment.dto.PayoutHistoryDto;
import com.br.backend.viamedia.payment.dto.PayoutInstallmentRowDto;
import com.br.backend.viamedia.payment.dto.PayoutLineDto;
import com.br.backend.viamedia.payment.dto.PayoutRequestDto;
import com.br.backend.viamedia.payment.enums.PayoutStatus;
import com.br.backend.viamedia.payment.enums.ReceivableLeg;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Consultas dos pedidos de pagamento em SQL nativo com {@link NamedParameterJdbcTemplate}. Tudo é filtrado pela conta
 * que recebe, por isso uma conta nunca vê os pedidos, os carros nem as campanhas de outra.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Repository
@RequiredArgsConstructor
public class PayoutRequestRepositoryImpl implements PayoutRequestCustomRepository {

	private static final List<String> ESTADOS_PAGAVEIS = Stream.of(CampaignVehicleStatus.INSTALLED, CampaignVehicleStatus.ACTIVE,
			CampaignVehicleStatus.REMOVED, CampaignVehicleStatus.COMPLETED, CampaignVehicleStatus.INCIDENT).map(Enum::name).toList();

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Optional<BeneficiaryRowDto> findBeneficiary(UUID organizationId) {
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("contaId", organizationId);

		String sql = """
				SELECT org.id id, org.name name, org.type type, org.iban iban, org.vat_regime vat_regime
				FROM organization org
				WHERE org.id = :contaId
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(BeneficiaryRowDto.class)).stream().findFirst();
	}

	@Override
	public List<PayoutCampaignRowDto> findPayoutCampaigns(UUID organizationId) {
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("contaId", organizationId)
				.addValue("estadosPagaveis", ESTADOS_PAGAVEIS);

		String sql = """
				SELECT
				    cmp.id campaign_id,
				    cmp.title title,
				    cmp.status status,
				    cmp.payment_by payment_by,
				    cmp.agency_org_id agency_org_id,
				    age.name agency_name,
				    cmp.payment_plan_kind payment_plan_kind,
				    cmp.payment_date payment_date,
				    cmp.payment_day payment_day,
				    cmp.starts_on starts_on,
				    cmp.ends_on ends_on,
				    cmp.monthly_amount monthly_amount,
				    cmp.amount_per_vehicle amount_per_vehicle
				FROM campaign cmp
				INNER JOIN organization age ON age.id = cmp.agency_org_id
				WHERE EXISTS (SELECT 1 FROM campaign_vehicle cvh
				              WHERE cvh.campaign_id = cmp.id AND cvh.organization_id = :contaId AND cvh.status IN (:estadosPagaveis))
				   OR EXISTS (SELECT 1 FROM payout_request por WHERE por.campaign_id = cmp.id AND por.beneficiary_org_id = :contaId)
				ORDER BY cmp.starts_on DESC, cmp.title
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PayoutCampaignRowDto.class));
	}

	@Override
	public List<PayoutLineDto> findPayableVehicles(UUID organizationId) {
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("contaId", organizationId)
				.addValue("estadosPagaveis", ESTADOS_PAGAVEIS);

		String sql = """
				SELECT
				    cvh.campaign_id campaign_id,
				    cvh.id campaign_vehicle_id,
				    cvh.plate plate,
				    usr.name driver_name
				FROM campaign_vehicle cvh
				LEFT JOIN "user" usr ON usr.id = cvh.driver_id
				WHERE cvh.organization_id = :contaId
				  AND cvh.status IN (:estadosPagaveis)
				ORDER BY cvh.plate
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PayoutLineDto.class));
	}

	@Override
	public List<PayoutInstallmentRowDto> findInstallments(UUID organizationId) {
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("contaId", organizationId);

		String sql = """
				SELECT por.id id, por.campaign_id campaign_id, por.installment installment, por.status status, por.due_on due_on,
				    por.amount amount, por.vat_amount vat_amount
				FROM payout_request por
				WHERE por.beneficiary_org_id = :contaId
				ORDER BY por.campaign_id, por.installment
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PayoutInstallmentRowDto.class));
	}

	@Override
	public List<PayoutRequestDto> findForBeneficiary(UUID organizationId) {
		return requests(organizationId, null);
	}

	@Override
	public List<PayoutLineDto> findLines(UUID organizationId) {
		return lines(organizationId, null);
	}

	@Override
	public List<PayoutHistoryDto> findHistory(UUID organizationId) {
		return history(organizationId, null);
	}

	@Override
	public List<PayoutRequestDto> findForPayerAgency(UUID agencyOrgId) {
		return requests(null, agencyOrgId);
	}

	@Override
	public List<PayoutLineDto> findLinesForPayerAgency(UUID agencyOrgId) {
		return lines(null, agencyOrgId);
	}

	@Override
	public List<PayoutHistoryDto> findHistoryForPayerAgency(UUID agencyOrgId) {
		return history(null, agencyOrgId);
	}

	@Override
	public Optional<UUID> findByInvoiceFile(UUID organizationId, UUID invoiceFileId) {
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("contaId", organizationId)
				.addValue("ficheiroId", invoiceFileId);

		String sql = """
				SELECT por.id
				FROM payout_request por
				WHERE por.beneficiary_org_id = :contaId
				  AND por.invoice_file_id = :ficheiroId
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class).stream().findFirst();
	}

	@Override
	public List<UUID> findReviewerIds(PaymentResponsibility paidBy, UUID agencyOrgId) {
		List<String> papeisAgencia = List.of(UserRole.AGENCY_ADMIN.name(), UserRole.AGENCY_USER.name());
		List<String> papeisFinanceiro = List.of(UserRole.PLATFORM_ADMIN.name(), UserRole.PLATFORM_FINANCE.name());
		boolean pagaAgencia = paidBy == PaymentResponsibility.AGENCY;

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("agenciaId", agencyOrgId)
				.addValue("papeisAgencia", papeisAgencia)
				.addValue("papeisFinanceiro", papeisFinanceiro)
				.addValue("pagaAgencia", pagaAgencia);

		String sql = """
				SELECT DISTINCT usr.id
				FROM "user" usr
				INNER JOIN user_role rol ON rol.user_id = usr.id
				WHERE (:pagaAgencia AND usr.organization_id = :agenciaId AND rol.role IN (:papeisAgencia))
				   OR (NOT :pagaAgencia AND rol.role IN (:papeisFinanceiro))
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class);
	}

	@Override
	public Optional<String> findUserName(UUID userId) {
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("utilizadorId", userId);

		String sql = """
				SELECT usr.name
				FROM "user" usr
				WHERE usr.id = :utilizadorId
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, String.class).stream().findFirst();
	}

	@Override
	public List<DirectBeneficiaryRowDto> findDirectBeneficiaries(UUID agencyOrgId) {
		String pagaAgencia = PaymentResponsibility.AGENCY.name();
		List<String> estadosSemPagamentos = List.of(CampaignStatus.DRAFT.name(), CampaignStatus.CANCELLED.name());

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("agenciaId", agencyOrgId)
				.addValue("pagaAgencia", pagaAgencia)
				.addValue("estadosSemPagamentos", estadosSemPagamentos)
				.addValue("estadosPagaveis", ESTADOS_PAGAVEIS);

		String sql = """
				SELECT
				    cmp.id campaign_id,
				    cmp.title title,
				    cmp.payment_plan_kind payment_plan_kind,
				    cmp.payment_date payment_date,
				    cmp.payment_day payment_day,
				    cmp.starts_on starts_on,
				    cmp.ends_on ends_on,
				    cmp.monthly_amount monthly_amount,
				    cmp.amount_per_vehicle amount_per_vehicle,
				    ben.id organization_id,
				    ben.name name,
				    ben.type type,
				    ben.iban iban,
				    ben.vat_regime vat_regime,
				    COUNT(cvh.id) vehicles
				FROM campaign cmp
				INNER JOIN campaign_vehicle cvh ON cvh.campaign_id = cmp.id AND cvh.status IN (:estadosPagaveis)
				INNER JOIN organization ben ON ben.id = cvh.organization_id
				WHERE cmp.agency_org_id = :agenciaId
				  AND cmp.payment_by = :pagaAgencia
				  AND cmp.status NOT IN (:estadosSemPagamentos)
				GROUP BY cmp.id, ben.id
				ORDER BY cmp.starts_on DESC, cmp.title, ben.name
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(DirectBeneficiaryRowDto.class));
	}

	@Override
	public List<UUID> findViaMediaPayoutIds(UUID campaignId, int installment) {
		String pagaViaMedia = PaymentResponsibility.VIA_MEDIA.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("prestacao", installment)
				.addValue("pagaViaMedia", pagaViaMedia);

		String sql = """
				SELECT por.id
				FROM payout_request por
				WHERE por.campaign_id = :campanhaId
				  AND por.installment = :prestacao
				  AND por.paid_by = :pagaViaMedia
				  AND NOT por.funds_received
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class);
	}

	@Override
	public List<UUID> findBeneficiaryUserIds(UUID organizationId) {
		List<String> papeisParticipante = List.of(UserRole.FLEET_MANAGER.name(), UserRole.INDEPENDENT_DRIVER.name());

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("contaId", organizationId)
				.addValue("papeisParticipante", papeisParticipante);

		String sql = """
				SELECT DISTINCT usr.id
				FROM "user" usr
				INNER JOIN user_role rol ON rol.user_id = usr.id
				WHERE usr.organization_id = :contaId
				  AND rol.role IN (:papeisParticipante)
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, UUID.class);
	}

	@Override
	public boolean isPaymentFileSharedWith(UUID fileId, UUID organizationId, boolean agencyAdmin) {
		String pagaAgencia = PaymentResponsibility.AGENCY.name();
		String pernaAgenciaViaMedia = ReceivableLeg.AGENCY_TO_PLATFORM.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("ficheiroId", fileId)
				.addValue("contaId", organizationId, Types.OTHER)
				.addValue("administradorAgencia", agencyAdmin)
				.addValue("pagaAgencia", pagaAgencia)
				.addValue("pernaAgenciaViaMedia", pernaAgenciaViaMedia);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM payout_request por
				    INNER JOIN campaign cmp ON cmp.id = por.campaign_id
				    WHERE :administradorAgencia
				      AND por.paid_by = :pagaAgencia
				      AND cmp.agency_org_id = :contaId
				      AND :ficheiroId IN (por.invoice_file_id, por.paid_proof_file_id)
				    UNION ALL
				    SELECT 1
				    FROM payout_request por
				    WHERE por.beneficiary_org_id = :contaId
				      AND por.paid_proof_file_id = :ficheiroId
				    UNION ALL
				    SELECT 1
				    FROM receivable rcv
				    INNER JOIN campaign cmp ON cmp.id = rcv.campaign_id
				    WHERE :administradorAgencia
				      AND rcv.leg = :pernaAgenciaViaMedia
				      AND cmp.agency_org_id = :contaId
				      AND :ficheiroId IN (rcv.proof_file_id, rcv.declared_proof_file_id)
				    UNION ALL
				    SELECT 1
				    FROM plan_charge pch
				    WHERE :administradorAgencia
				      AND pch.agency_org_id = :contaId
				      AND pch.proof_file_id = :ficheiroId)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

	private List<PayoutRequestDto> requests(UUID beneficiaryOrgId, UUID agencyOrgId) {
		String nomeViaMedia = "Via Media, Lda.";
		String pagaAgencia = PaymentResponsibility.AGENCY.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("contaId", beneficiaryOrgId, Types.OTHER)
				.addValue("agenciaId", agencyOrgId, Types.OTHER)
				.addValue("nomeViaMedia", nomeViaMedia)
				.addValue("pagaAgencia", pagaAgencia);

		String sql = """
				SELECT
				    por.id id,
				    por.beneficiary_org_id beneficiary_org_id,
				    ben.name beneficiary_name,
				    ben.type beneficiary_type,
				    por.iban iban,
				    por.campaign_id campaign_id,
				    cmp.title campaign_title,
				    por.period_from period_from,
				    por.period_to period_to,
				    por.installment installment,
				    por.due_on due_on,
				    por.amount amount,
				    por.vat_amount vat_amount,
				    por.status status,
				    por.paid_by paid_by,
				    CASE WHEN por.paid_by = :pagaAgencia THEN COALESCE(pag.name, age.name) ELSE :nomeViaMedia END payer_name,
				    por.funds_received funds_received,
				    por.rejection_reason rejection_reason,
				    por.batch_id batch_id,
				    por.exported_at exported_at,
				    por.created_at requested_at,
				    por.paid_at paid_at,
				    prf.original_name paid_proof_name,
				    por.invoice_type invoice_type,
				    por.invoice_file_id invoice_file_id,
				    inv.original_name invoice_file_name,
				    por.invoice_number invoice_number,
				    por.invoice_amount invoice_amount,
				    por.invoice_uploaded_at invoice_uploaded_at
				FROM payout_request por
				INNER JOIN organization ben ON ben.id = por.beneficiary_org_id
				INNER JOIN campaign cmp ON cmp.id = por.campaign_id
				INNER JOIN organization age ON age.id = cmp.agency_org_id
				LEFT JOIN organization pag ON pag.id = por.payer_org_id
				LEFT JOIN stored_file inv ON inv.id = por.invoice_file_id
				LEFT JOIN stored_file prf ON prf.id = por.paid_proof_file_id
				WHERE (CAST(:contaId AS uuid) IS NULL OR por.beneficiary_org_id = :contaId)
				  AND (CAST(:agenciaId AS uuid) IS NULL OR (por.paid_by = :pagaAgencia AND cmp.agency_org_id = :agenciaId))
				ORDER BY por.created_at DESC, por.installment DESC
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PayoutRequestDto.class));
	}

	private List<PayoutLineDto> lines(UUID beneficiaryOrgId, UUID agencyOrgId) {
		String pagaAgencia = PaymentResponsibility.AGENCY.name();
		String separadorEstados = ",";
		String ordemDosEstados = Arrays.stream(PayoutStatus.values()).map(Enum::name).collect(Collectors.joining(separadorEstados));

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("contaId", beneficiaryOrgId, Types.OTHER)
				.addValue("agenciaId", agencyOrgId, Types.OTHER)
				.addValue("pagaAgencia", pagaAgencia)
				.addValue("ordemDosEstados", ordemDosEstados)
				.addValue("separadorEstados", separadorEstados);

		String sql = """
				SELECT
				    pol.payout_id payout_id,
				    pol.campaign_vehicle_id campaign_vehicle_id,
				    pol.plate plate,
				    CASE WHEN CAST(:agenciaId AS uuid) IS NULL THEN usr.name END driver_name,
				    pol.amount amount
				FROM payout_line pol
				INNER JOIN payout_request por ON por.id = pol.payout_id
				INNER JOIN campaign cmp ON cmp.id = por.campaign_id
				INNER JOIN campaign_vehicle cvh ON cvh.id = pol.campaign_vehicle_id
				LEFT JOIN "user" usr ON usr.id = cvh.driver_id
				WHERE (CAST(:contaId AS uuid) IS NULL OR por.beneficiary_org_id = :contaId)
				  AND (CAST(:agenciaId AS uuid) IS NULL OR (por.paid_by = :pagaAgencia AND cmp.agency_org_id = :agenciaId))
				ORDER BY pol.plate
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PayoutLineDto.class));
	}

	private List<PayoutHistoryDto> history(UUID beneficiaryOrgId, UUID agencyOrgId) {
		String pagaAgencia = PaymentResponsibility.AGENCY.name();
		String separadorEstados = ",";
		String ordemDosEstados = Arrays.stream(PayoutStatus.values()).map(Enum::name).collect(Collectors.joining(separadorEstados));

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("contaId", beneficiaryOrgId, Types.OTHER)
				.addValue("agenciaId", agencyOrgId, Types.OTHER)
				.addValue("pagaAgencia", pagaAgencia)
				.addValue("ordemDosEstados", ordemDosEstados)
				.addValue("separadorEstados", separadorEstados);

		String sql = """
				SELECT
				    psc.payout_id payout_id,
				    psc.created_at "at",
				    psc.status status,
				    psc.changed_by_name "by",
				    psc.note note
				FROM payout_status_change psc
				INNER JOIN payout_request por ON por.id = psc.payout_id
				INNER JOIN campaign cmp ON cmp.id = por.campaign_id
				WHERE (CAST(:contaId AS uuid) IS NULL OR por.beneficiary_org_id = :contaId)
				  AND (CAST(:agenciaId AS uuid) IS NULL OR (por.paid_by = :pagaAgencia AND cmp.agency_org_id = :agenciaId))
				ORDER BY psc.created_at, ARRAY_POSITION(STRING_TO_ARRAY(:ordemDosEstados, :separadorEstados), psc.status), psc.id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PayoutHistoryDto.class));
	}

}

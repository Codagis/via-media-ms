package com.br.backend.viamedia.payment.repository;

import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.payment.dto.IssueRecipientDto;
import com.br.backend.viamedia.payment.dto.IssueViewer;
import com.br.backend.viamedia.payment.dto.PaymentIssueDto;
import com.br.backend.viamedia.payment.dto.PaymentIssueFilter;
import com.br.backend.viamedia.payment.dto.PaymentIssueMessageDto;
import com.br.backend.viamedia.payment.dto.PaymentTargetDto;
import com.br.backend.viamedia.payment.enums.IssueKind;
import com.br.backend.viamedia.payment.enums.IssueSide;
import com.br.backend.viamedia.payment.enums.IssueStatus;
import com.br.backend.viamedia.payment.enums.PayoutStatus;
import com.br.backend.viamedia.payment.enums.ReceivableLeg;
import com.br.backend.viamedia.payment.enums.ReceivableStatus;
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

/**
 * Consultas dos problemas de pagamento em SQL nativo com {@link NamedParameterJdbcTemplate}. A CTE {@code alv} junta os
 * três tipos de pagamento (recibo do participante, pagamento entre empresas e repasse da frota) com as duas partes de
 * cada um: quem recebe e quem paga são uma conta, uma pessoa (o motorista do repasse) ou a Via Media. O lado de quem
 * está a ver é calculado na consulta, por isso só se devolve o que a pessoa pode ver.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
@Repository
@RequiredArgsConstructor
public class PaymentIssueRepositoryImpl implements PaymentIssueCustomRepository {

	private static final String PAGAMENTOS = """
			WITH alv AS (
			    SELECT
			        :tipoRecibo kind,
			        por.id target_id,
			        por.campaign_id campaign_id,
			        :tituloPrestacao || por.installment title,
			        por.amount + por.vat_amount amount,
			        por.status target_status,
			        por.status = :estadoPago paid,
			        por.beneficiary_org_id receiver_org_id,
			        CAST(NULL AS uuid) receiver_user_id,
			        FALSE receiver_platform,
			        CASE WHEN por.paid_by = :pagoPelaAgencia THEN COALESCE(por.payer_org_id, cmp.agency_org_id) END payer_org_id,
			        por.paid_by = :pagoPelaViaMedia payer_platform
			    FROM payout_request por
			    INNER JOIN campaign cmp ON cmp.id = por.campaign_id
			    UNION ALL
			    SELECT
			        :tipoEntreEmpresas,
			        rcv.id,
			        rcv.campaign_id,
			        CASE WHEN rcv.leg = :pernaMarcaAgencia THEN :tituloPagamentoMarca ELSE :tituloPrestacaoViaMedia END,
			        rcv.amount,
			        rcv.status,
			        rcv.status = :estadoRecebido OR rcv.declared_paid_at IS NOT NULL,
			        CASE WHEN rcv.leg = :pernaMarcaAgencia THEN COALESCE(rcv.to_org_id, cmp.agency_org_id) END,
			        CAST(NULL AS uuid),
			        rcv.leg = :pernaAgenciaViaMedia,
			        rcv.from_org_id,
			        FALSE
			    FROM receivable rcv
			    INNER JOIN campaign cmp ON cmp.id = rcv.campaign_id
			    UNION ALL
			    SELECT
			        :tipoRepasse,
			        fdp.id,
			        fdp.campaign_id,
			        :tituloRepasse || TO_CHAR(fdp.reference_month, :formatoMes),
			        fdp.amount,
			        :estadoPago,
			        TRUE,
			        CAST(NULL AS uuid),
			        fdp.driver_user_id,
			        FALSE,
			        fdp.fleet_org_id,
			        FALSE
			    FROM fleet_driver_payment fdp
			)
			""";

	private static final String LADO_DA_PARTE = """
			CASE
			    WHEN (alv.receiver_platform AND :plataforma)
			      OR (alv.receiver_org_id = :organizacaoId AND :empresa)
			      OR alv.receiver_user_id = :utilizadorId THEN :ladoQuemRecebe
			    WHEN (alv.payer_platform AND :plataforma)
			      OR (alv.payer_org_id = :organizacaoId AND :empresa) THEN :ladoQuemPaga
			END""";

	private static final String PROBLEMAS_VISIVEIS = """
			%s,
			pro AS (
			    SELECT
			        pis.id issue_id,
			        pis.kind kind,
			        pis.target_id target_id,
			        pis.campaign_id campaign_id,
			        pis.reason reason,
			        pis.note note,
			        pis.status status,
			        pis.opened_by_side opened_by_side,
			        pis.opened_by opened_by,
			        pis.created_at created_at,
			        pis.escalated_at escalated_at,
			        pis.escalated_by escalated_by,
			        pis.resolved_at resolved_at,
			        pis.resolved_by resolved_by,
			        pis.resolution_note resolution_note,
			        alv.title title,
			        alv.amount amount,
			        alv.target_status target_status,
			        alv.receiver_org_id receiver_org_id,
			        alv.receiver_user_id receiver_user_id,
			        alv.payer_org_id payer_org_id,
			        alv.receiver_platform OR alv.payer_platform platform_is_party,
			        COALESCE(%s, CASE WHEN :plataforma AND pis.escalated_at IS NOT NULL THEN :ladoViaMedia END) me
			    FROM payment_issue pis
			    INNER JOIN alv ON alv.kind = pis.kind AND alv.target_id = pis.target_id
			)
			""".formatted(PAGAMENTOS, LADO_DA_PARTE);

	private static final String FILTROS = """
			WHERE pro.me IS NOT NULL
			  AND (CAST(:problemaId AS uuid) IS NULL OR pro.issue_id = :problemaId)
			  AND (CAST(:resolvido AS boolean) IS NULL OR (pro.status = :estadoResolvido) = :resolvido)
			  AND (CAST(:tipo AS varchar) IS NULL OR pro.kind = :tipo)
			""";

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Page<PaymentIssueDto> findVisible(IssueViewer viewer, PaymentIssueFilter filter, Pageable pageable) {

		int quantidadeMaxima = pageable.getPageSize();
		long linhasIgnoradas = pageable.getOffset();
		String tipo = Optional.ofNullable(filter.kind()).map(IssueKind::name).orElse(null);

		MapSqlParameterSource params = valoresFixos(viewer)
				.addValue("problemaId", null, Types.OTHER)
				.addValue("resolvido", filter.resolved(), Types.BOOLEAN)
				.addValue("tipo", tipo, Types.VARCHAR)
				.addValue("quantidadeMaxima", quantidadeMaxima)
				.addValue("linhasIgnoradas", linhasIgnoradas);

		String sql = consultaDosProblemas();

		String sqlTotal = """
				%s
				SELECT COUNT(*)
				FROM pro
				%s
				""".formatted(PROBLEMAS_VISIVEIS, FILTROS);

		List<PaymentIssueDto> pagina = namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PaymentIssueDto.class));
		Long total = namedParameterJdbcTemplate.queryForObject(sqlTotal, params, Long.class);
		return new PageImpl<>(pagina, pageable, total);
	}

	@Override
	public Optional<PaymentIssueDto> findVisible(IssueViewer viewer, UUID issueId) {

		int apenasUmProblema = 1;
		long nenhumaLinhaIgnorada = 0;

		MapSqlParameterSource params = valoresFixos(viewer)
				.addValue("problemaId", issueId, Types.OTHER)
				.addValue("resolvido", null, Types.BOOLEAN)
				.addValue("tipo", null, Types.VARCHAR)
				.addValue("quantidadeMaxima", apenasUmProblema)
				.addValue("linhasIgnoradas", nenhumaLinhaIgnorada);

		String sql = consultaDosProblemas();

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PaymentIssueDto.class)).stream().findFirst();
	}

	@Override
	public List<PaymentIssueMessageDto> findMessages(UUID issueId) {

		MapSqlParameterSource params = new MapSqlParameterSource().addValue("problemaId", issueId);

		String sql = """
				SELECT
				    msg.id id,
				    msg.created_at "at",
				    msg.author_name byName,
				    msg.side side,
				    msg.text "text",
				    msg.attachment_file_id fileId,
				    msg.event event
				FROM payment_issue_message msg
				WHERE msg.issue_id = :problemaId
				ORDER BY msg.created_at, msg.id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PaymentIssueMessageDto.class));
	}

	@Override
	public boolean existsVisibleAttachment(IssueViewer viewer, UUID fileId) {

		MapSqlParameterSource params = valoresFixos(viewer).addValue("ficheiroId", fileId);

		String sql = """
				%s
				SELECT EXISTS (
				    SELECT 1
				    FROM pro
				    INNER JOIN payment_issue_message msg ON msg.issue_id = pro.issue_id
				    WHERE pro.me IS NOT NULL
				      AND msg.attachment_file_id = :ficheiroId
				)
				""".formatted(PROBLEMAS_VISIVEIS);

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

	@Override
	public Optional<PaymentTargetDto> findTarget(IssueViewer viewer, IssueKind kind, UUID targetId) {

		MapSqlParameterSource params = valoresFixos(viewer)
				.addValue("tipo", kind.name())
				.addValue("pagamentoId", targetId);

		String sql = """
				%s
				SELECT
				    alv.kind kind,
				    alv.target_id targetId,
				    alv.campaign_id campaignId,
				    alv.target_status targetStatus,
				    alv.paid paid,
				    %s me,
				    alv.receiver_platform OR alv.payer_platform platformIsParty
				FROM alv
				WHERE alv.kind = :tipo
				  AND alv.target_id = :pagamentoId
				""".formatted(PAGAMENTOS, LADO_DA_PARTE);

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PaymentTargetDto.class)).stream().findFirst();
	}

	@Override
	public List<IssueRecipientDto> findRecipients(IssueKind kind, UUID targetId) {

		List<String> papeisAgencia = List.of(UserRole.AGENCY_ADMIN.name(), UserRole.AGENCY_USER.name());
		List<String> papeisEquipaViaMedia = List.of(UserRole.PLATFORM_ADMIN.name(), UserRole.PLATFORM_OPS.name(), UserRole.PLATFORM_FINANCE.name());
		String papelMarca = UserRole.ADVERTISER_USER.name();
		String papelGestorFrota = UserRole.FLEET_MANAGER.name();
		String areaViaMedia = "/admin";
		String areaAgencia = "/agency";
		String areaMarca = "/brand";
		String areaFrota = "/fleet";
		String areaMotorista = "/driver";

		MapSqlParameterSource params = valoresFixos(IssueViewer.nobody())
				.addValue("tipo", kind.name())
				.addValue("pagamentoId", targetId)
				.addValue("papeisAgencia", papeisAgencia)
				.addValue("papeisEquipaViaMedia", papeisEquipaViaMedia)
				.addValue("papelMarca", papelMarca)
				.addValue("papelGestorFrota", papelGestorFrota)
				.addValue("areaViaMedia", areaViaMedia)
				.addValue("areaAgencia", areaAgencia)
				.addValue("areaMarca", areaMarca)
				.addValue("areaFrota", areaFrota)
				.addValue("areaMotorista", areaMotorista);

		String sql = """
				%s,
				lad AS (
				    SELECT usr.id user_id, :ladoQuemRecebe side
				    FROM alv
				    INNER JOIN "user" usr
				        ON (usr.organization_id = alv.receiver_org_id
				            AND EXISTS (SELECT 1 FROM user_role rol WHERE rol.user_id = usr.id AND rol.role IN (:papeisEmpresa)))
				        OR usr.id = alv.receiver_user_id
				        OR (alv.receiver_platform
				            AND EXISTS (SELECT 1 FROM user_role rol WHERE rol.user_id = usr.id AND rol.role IN (:papeisPlataforma)))
				    WHERE alv.kind = :tipo
				      AND alv.target_id = :pagamentoId
				    UNION ALL
				    SELECT usr.id, :ladoQuemPaga
				    FROM alv
				    INNER JOIN "user" usr
				        ON (usr.organization_id = alv.payer_org_id
				            AND EXISTS (SELECT 1 FROM user_role rol WHERE rol.user_id = usr.id AND rol.role IN (:papeisEmpresa)))
				        OR (alv.payer_platform
				            AND EXISTS (SELECT 1 FROM user_role rol WHERE rol.user_id = usr.id AND rol.role IN (:papeisPlataforma)))
				    WHERE alv.kind = :tipo
				      AND alv.target_id = :pagamentoId
				    UNION ALL
				    SELECT usr.id, :ladoViaMedia
				    FROM "user" usr
				    WHERE EXISTS (SELECT 1 FROM user_role rol WHERE rol.user_id = usr.id AND rol.role IN (:papeisPlataforma))
				)
				SELECT
				    lad.user_id userId,
				    lad.side side,
				    CASE
				        WHEN EXISTS (SELECT 1 FROM user_role rol WHERE rol.user_id = lad.user_id AND rol.role IN (:papeisEquipaViaMedia)) THEN :areaViaMedia
				        WHEN EXISTS (SELECT 1 FROM user_role rol WHERE rol.user_id = lad.user_id AND rol.role IN (:papeisAgencia)) THEN :areaAgencia
				        WHEN EXISTS (SELECT 1 FROM user_role rol WHERE rol.user_id = lad.user_id AND rol.role = :papelMarca) THEN :areaMarca
				        WHEN EXISTS (SELECT 1 FROM user_role rol WHERE rol.user_id = lad.user_id AND rol.role = :papelGestorFrota) THEN :areaFrota
				        ELSE :areaMotorista
				    END area
				FROM lad
				""".formatted(PAGAMENTOS);

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(IssueRecipientDto.class));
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

	private static String consultaDosProblemas() {
		return """
				%s
				SELECT
				    pro.issue_id issueId,
				    pro.kind kind,
				    pro.target_id id,
				    pro.campaign_id campaignId,
				    cmp.title campaignTitle,
				    pro.title title,
				    pro.amount amount,
				    COALESCE(rco.name, rus.name, :nomeViaMedia) receiverName,
				    COALESCE(pyo.name, :nomeViaMedia) payerName,
				    pro.me me,
				    pro.platform_is_party platformIsParty,
				    pro.status status,
				    pro.target_status targetStatus,
				    pro.reason reason,
				    pro.note note,
				    pro.opened_by_side openedBy,
				    opu.name openedByName,
				    pro.created_at openedAt,
				    pro.escalated_at escalatedAt,
				    esu.name escalatedByName,
				    pro.resolved_at resolvedAt,
				    reu.name resolvedByName,
				    pro.resolution_note resolutionNote,
				    COALESCE((SELECT MAX(msg.created_at) FROM payment_issue_message msg WHERE msg.issue_id = pro.issue_id), pro.created_at) lastAt
				FROM pro
				INNER JOIN campaign cmp ON cmp.id = pro.campaign_id
				LEFT JOIN organization rco ON rco.id = pro.receiver_org_id
				LEFT JOIN "user" rus ON rus.id = pro.receiver_user_id
				LEFT JOIN organization pyo ON pyo.id = pro.payer_org_id
				LEFT JOIN "user" opu ON opu.id = pro.opened_by
				LEFT JOIN "user" esu ON esu.id = pro.escalated_by
				LEFT JOIN "user" reu ON reu.id = pro.resolved_by
				%s
				ORDER BY pro.status = :estadoResolvido, lastAt DESC, issueId DESC
				LIMIT :quantidadeMaxima OFFSET :linhasIgnoradas
				""".formatted(PROBLEMAS_VISIVEIS, FILTROS);
	}

	private static MapSqlParameterSource valoresFixos(IssueViewer viewer) {

		String tipoRecibo = IssueKind.PAYOUT.name();
		String tipoEntreEmpresas = IssueKind.RECEIVABLE.name();
		String tipoRepasse = IssueKind.REPASSE.name();
		String estadoPago = PayoutStatus.PAID.name();
		String estadoRecebido = ReceivableStatus.PAID.name();
		String estadoResolvido = IssueStatus.RESOLVED.name();
		String pagoPelaAgencia = PaymentResponsibility.AGENCY.name();
		String pagoPelaViaMedia = PaymentResponsibility.VIA_MEDIA.name();
		String pernaMarcaAgencia = ReceivableLeg.BRAND_TO_AGENCY.name();
		String pernaAgenciaViaMedia = ReceivableLeg.AGENCY_TO_PLATFORM.name();
		String tituloPrestacao = "Prestação ";
		String tituloPagamentoMarca = "Pagamento da marca";
		String tituloPrestacaoViaMedia = "Prestação à Via Media";
		String tituloRepasse = "Repasse de ";
		String formatoMes = "MM/YYYY";
		String nomeViaMedia = "Via Media";
		String ladoQuemRecebe = IssueSide.REPORTER.name();
		String ladoQuemPaga = IssueSide.PAYER.name();
		String ladoViaMedia = IssueSide.PLATFORM.name();
		List<String> papeisPlataforma = IssueViewer.PLATFORM_ROLES.stream().map(UserRole::name).toList();
		List<String> papeisEmpresa = IssueViewer.COMPANY_ROLES.stream().map(UserRole::name).toList();

		return new MapSqlParameterSource()
				.addValue("tipoRecibo", tipoRecibo)
				.addValue("tipoEntreEmpresas", tipoEntreEmpresas)
				.addValue("tipoRepasse", tipoRepasse)
				.addValue("estadoPago", estadoPago)
				.addValue("estadoRecebido", estadoRecebido)
				.addValue("estadoResolvido", estadoResolvido)
				.addValue("pagoPelaAgencia", pagoPelaAgencia)
				.addValue("pagoPelaViaMedia", pagoPelaViaMedia)
				.addValue("pernaMarcaAgencia", pernaMarcaAgencia)
				.addValue("pernaAgenciaViaMedia", pernaAgenciaViaMedia)
				.addValue("tituloPrestacao", tituloPrestacao)
				.addValue("tituloPagamentoMarca", tituloPagamentoMarca)
				.addValue("tituloPrestacaoViaMedia", tituloPrestacaoViaMedia)
				.addValue("tituloRepasse", tituloRepasse)
				.addValue("formatoMes", formatoMes)
				.addValue("nomeViaMedia", nomeViaMedia)
				.addValue("ladoQuemRecebe", ladoQuemRecebe)
				.addValue("ladoQuemPaga", ladoQuemPaga)
				.addValue("ladoViaMedia", ladoViaMedia)
				.addValue("papeisPlataforma", papeisPlataforma)
				.addValue("papeisEmpresa", papeisEmpresa)
				.addValue("utilizadorId", viewer.userId(), Types.OTHER)
				.addValue("organizacaoId", viewer.organizationId(), Types.OTHER)
				.addValue("plataforma", viewer.platform())
				.addValue("empresa", viewer.company());
	}

}

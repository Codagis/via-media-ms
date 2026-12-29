package com.br.backend.viamedia.identity.repository;

import com.br.backend.viamedia.identity.dto.AuthenticatedUserDto;
import com.br.backend.viamedia.identity.dto.CompanyMemberDto;
import com.br.backend.viamedia.identity.dto.ExportedCampaignDto;
import com.br.backend.viamedia.identity.dto.ExportedConsentDto;
import com.br.backend.viamedia.identity.dto.ExportedPaymentDto;
import com.br.backend.viamedia.identity.dto.ExportedProfileDto;
import com.br.backend.viamedia.identity.dto.ExportedVehicleDto;
import com.br.backend.viamedia.identity.dto.UserProfileDto;
import com.br.backend.viamedia.identity.dto.UserSearchFilter;
import com.br.backend.viamedia.identity.dto.UserSummaryDto;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.enums.UserStatus;
import com.br.backend.viamedia.organization.enums.AccountApproval;
import com.br.backend.viamedia.organization.enums.OrganizationType;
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
import java.util.Set;
import java.util.UUID;

/**
 * Consultas de leitura das pessoas em SQL nativo com {@link NamedParameterJdbcTemplate}. Cada coluna tem
 * um alias com o nome da propriedade do DTO, que o {@link BeanPropertyRowMapper} preenche. Os valores
 * fixos das consultas são variáveis do próprio método, passadas como parâmetros.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Repository
@RequiredArgsConstructor
public class UserRepositoryImpl implements UserCustomRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public Optional<AuthenticatedUserDto> findAuthenticatedBySubject(String externalSubject) {

		String separadorCodigosNivelAcesso = ",";
		String semNiveisAcesso = "";

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("externalSubject", externalSubject)
				.addValue("separadorCodigosNivelAcesso", separadorCodigosNivelAcesso)
				.addValue("semNiveisAcesso", semNiveisAcesso);

		String sql = """
				SELECT
				    usr.id id,
				    usr.organization_id organizationId,
				    usr.external_subject subject,
				    usr.name name,
				    usr.email email,
				    usr.status status,
				    usr.status_reason statusReason,
				    COALESCE((
				        SELECT STRING_AGG(rol.role, :separadorCodigosNivelAcesso ORDER BY rol.role)
				        FROM user_role rol
				        WHERE rol.user_id = usr.id
				    ), :semNiveisAcesso) roles,
				    usr.mfa_enabled mfaEnabled
				FROM "user" usr
				WHERE usr.external_subject = :externalSubject
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(AuthenticatedUserDto.class)).stream().findFirst();
	}

	@Override
	public Optional<UserProfileDto> findProfile(UUID userId, String termsVersion, String privacyVersion) {

		String separadorCodigosNivelAcesso = ",";
		String semNiveisAcesso = "";
		String contaRecusada = AccountApproval.REJECTED.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("userId", userId)
				.addValue("separadorCodigosNivelAcesso", separadorCodigosNivelAcesso)
				.addValue("semNiveisAcesso", semNiveisAcesso)
				.addValue("contaRecusada", contaRecusada)
				.addValue("versaoTermosEmVigor", termsVersion)
				.addValue("versaoPrivacidadeEmVigor", privacyVersion);

		String sql = """
				SELECT
				    usr.id id,
				    usr.name name,
				    usr.email email,
				    usr.phone phone,
				    org.id organizationId,
				    org.name organizationName,
				    org.type organizationType,
				    org.approval approval,
				    CASE WHEN org.approval = :contaRecusada THEN org.approval_note END approvalNote,
				    org.direct_brand directBrand,
				    COALESCE((
				        SELECT STRING_AGG(rol.role, :separadorCodigosNivelAcesso ORDER BY rol.role)
				        FROM user_role rol
				        WHERE rol.user_id = usr.id
				    ), :semNiveisAcesso) roles,
				    usr.status status,
				    usr.status_reason statusReason,
				    NOT EXISTS (
				        SELECT 1
				        FROM terms_acceptance tac
				        WHERE tac.user_id = usr.id
				          AND tac.terms_version = :versaoTermosEmVigor
				          AND tac.privacy_version = :versaoPrivacidadeEmVigor
				    ) termsAcceptanceRequired,
				    usr.mfa_enabled mfaEnabled,
				    usr.last_login_at lastLoginAt,
				    usr.created_at createdAt
				FROM "user" usr
				INNER JOIN organization org ON usr.organization_id = org.id
				WHERE usr.id = :userId
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(UserProfileDto.class)).stream().findFirst();
	}

	@Override
	public Page<UserSummaryDto> search(UserSearchFilter filter, Pageable pageable) {

		String separadorCodigosNivelAcesso = ",";
		String semNiveisAcesso = "";
		String caractereEscapeLike = "\\";
		String statusFiltrado = Optional.ofNullable(filter.status()).map(Enum::name).orElse(null);
		String nivelAcessoFiltrado = Optional.ofNullable(filter.role()).map(Enum::name).orElse(null);
		String padraoNomeOuEmail = padraoContem(filter.text(), caractereEscapeLike);
		int quantidadeMaxima = pageable.getPageSize();
		long linhasIgnoradas = pageable.getOffset();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("organizationId", filter.organizationId(), Types.OTHER)
				.addValue("statusFiltrado", statusFiltrado, Types.VARCHAR)
				.addValue("nivelAcessoFiltrado", nivelAcessoFiltrado, Types.VARCHAR)
				.addValue("padraoNomeOuEmail", padraoNomeOuEmail, Types.VARCHAR)
				.addValue("caractereEscapeLike", caractereEscapeLike)
				.addValue("separadorCodigosNivelAcesso", separadorCodigosNivelAcesso)
				.addValue("semNiveisAcesso", semNiveisAcesso)
				.addValue("quantidadeMaxima", quantidadeMaxima)
				.addValue("linhasIgnoradas", linhasIgnoradas);

		String filtros = """
				FROM "user" usr
				INNER JOIN organization org ON usr.organization_id = org.id
				WHERE (CAST(:organizationId AS uuid) IS NULL OR usr.organization_id = :organizationId)
				  AND (CAST(:statusFiltrado AS varchar) IS NULL OR usr.status = :statusFiltrado)
				  AND (
				      CAST(:nivelAcessoFiltrado AS varchar) IS NULL
				      OR EXISTS (SELECT 1 FROM user_role flt WHERE flt.user_id = usr.id AND flt.role = :nivelAcessoFiltrado)
				  )
				  AND (
				      CAST(:padraoNomeOuEmail AS varchar) IS NULL
				      OR usr.name ILIKE :padraoNomeOuEmail ESCAPE :caractereEscapeLike
				      OR usr.email ILIKE :padraoNomeOuEmail ESCAPE :caractereEscapeLike
				  )
				""";

		String sql = """
				SELECT
				    usr.id id,
				    usr.name name,
				    usr.email email,
				    org.id organizationId,
				    org.name organizationName,
				    COALESCE((
				        SELECT STRING_AGG(rol.role, :separadorCodigosNivelAcesso ORDER BY rol.role)
				        FROM user_role rol
				        WHERE rol.user_id = usr.id
				    ), :semNiveisAcesso) roles,
				    usr.status status,
				    usr.mfa_enabled mfaEnabled,
				    usr.external_subject IS NOT NULL identityLinked,
				    usr.created_at createdAt
				%s
				ORDER BY usr.created_at DESC, usr.id
				LIMIT :quantidadeMaxima OFFSET :linhasIgnoradas
				""".formatted(filtros);

		String sqlTotal = """
				SELECT COUNT(*)
				%s
				""".formatted(filtros);

		List<UserSummaryDto> pagina = namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(UserSummaryDto.class));
		Long total = namedParameterJdbcTemplate.queryForObject(sqlTotal, params, Long.class);
		return new PageImpl<>(pagina, pageable, total);
	}

	@Override
	public boolean existsByEmail(String email) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("email", email);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM "user" usr
				    WHERE LOWER(usr.email) = LOWER(:email)
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

	@Override
	public boolean existsWithRole(UserRole role) {

		String codigoNivelAcesso = role.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("codigoNivelAcesso", codigoNivelAcesso);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM user_role rol
				    WHERE rol.role = :codigoNivelAcesso
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

	@Override
	public Optional<ExportedProfileDto> findExportedProfile(UUID userId) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("userId", userId);

		String sql = """
				SELECT
				    usr.name name,
				    usr.email email,
				    usr.phone phone,
				    usr.nif taxNumber,
				    usr.iban ownCarIban,
				    org.name organizationName,
				    org.type organizationType,
				    usr.status status,
				    usr.notify_new_campaigns notifyNewCampaigns,
				    usr.notify_marketing notifyMarketing,
				    usr.created_at createdAt,
				    usr.last_login_at lastLoginAt
				FROM "user" usr
				    JOIN organization org ON org.id = usr.organization_id
				WHERE usr.id = :userId
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(ExportedProfileDto.class)).stream().findFirst();
	}

	@Override
	public List<ExportedVehicleDto> findExportedVehicles(UUID userId) {

		String contaIndependente = OrganizationType.INDEPENDENT.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("userId", userId)
				.addValue("contaIndependente", contaIndependente);

		String sql = """
				SELECT
				    vei.plate plate,
				    vei.brand brand,
				    vei.model model,
				    vei.manufacture_year manufactureYear,
				    vei.district district,
				    vei.municipality municipality,
				    vei.status status,
				    vei.created_at createdAt
				FROM vehicle vei
				    JOIN "user" usr ON usr.id = :userId
				    JOIN organization org ON org.id = usr.organization_id
				WHERE vei.driver_id = usr.id
				    OR (org.type = :contaIndependente AND vei.owner_org_id = org.id)
				ORDER BY vei.created_at
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(ExportedVehicleDto.class));
	}

	@Override
	public List<ExportedCampaignDto> findExportedCampaigns(UUID userId) {

		String contaIndependente = OrganizationType.INDEPENDENT.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("userId", userId)
				.addValue("contaIndependente", contaIndependente);

		String sql = """
				SELECT
				    cmp.title campaignTitle,
				    cmp.advertiser_name advertiserName,
				    cve.plate plate,
				    cve.status status,
				    cve.booked_from bookedFrom,
				    cve.booked_to bookedTo,
				    cve.installed_at installedAt,
				    cve.removed_at removedAt,
				    cve.km_total kmTotal
				FROM campaign_vehicle cve
				    JOIN campaign cmp ON cmp.id = cve.campaign_id
				    JOIN "user" usr ON usr.id = :userId
				    JOIN organization org ON org.id = usr.organization_id
				WHERE cve.driver_id = usr.id
				    OR (org.type = :contaIndependente AND cve.organization_id = org.id)
				ORDER BY cve.booked_from DESC
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(ExportedCampaignDto.class));
	}

	@Override
	public List<ExportedPaymentDto> findExportedPayments(UUID userId) {

		String contaIndependente = OrganizationType.INDEPENDENT.name();
		String origemCampanha = "CAMPAIGN";
		String origemFrota = "FLEET";
		String pagamentoFeito = "PAID";

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("userId", userId)
				.addValue("contaIndependente", contaIndependente)
				.addValue("origemCampanha", origemCampanha)
				.addValue("origemFrota", origemFrota)
				.addValue("pagamentoFeito", pagamentoFeito);

		String sql = """
				SELECT
				    :origemCampanha source,
				    cmp.title campaignTitle,
				    pay.amount amount,
				    pay.status status,
				    pay.due_on dueOn,
				    pay.paid_at paidAt
				FROM payout_request pay
				    JOIN campaign cmp ON cmp.id = pay.campaign_id
				    JOIN "user" usr ON usr.id = :userId
				    JOIN organization org ON org.id = usr.organization_id
				WHERE org.type = :contaIndependente
				    AND pay.beneficiary_org_id = org.id
				UNION ALL
				SELECT
				    :origemFrota source,
				    cmp.title campaignTitle,
				    fdp.amount amount,
				    :pagamentoFeito status,
				    fdp.reference_month dueOn,
				    fdp.paid_at paidAt
				FROM fleet_driver_payment fdp
				    JOIN campaign cmp ON cmp.id = fdp.campaign_id
				WHERE fdp.driver_user_id = :userId
				ORDER BY dueOn DESC
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(ExportedPaymentDto.class));
	}

	@Override
	public List<ExportedConsentDto> findExportedConsents(UUID userId) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("userId", userId);

		String sql = """
				SELECT
				    tac.terms_version termsVersion,
				    tac.privacy_version privacyVersion,
				    tac.created_at acceptedAt
				FROM terms_acceptance tac
				WHERE tac.user_id = :userId
				ORDER BY tac.created_at
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(ExportedConsentDto.class));
	}

	@Override
	public long countOpenMembers(UUID organizationId) {

		String contaEncerrada = UserStatus.CLOSED.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("organizationId", organizationId)
				.addValue("contaEncerrada", contaEncerrada);

		String sql = """
				SELECT COUNT(*)
				FROM "user" usr
				WHERE usr.organization_id = :organizationId
				    AND usr.status <> :contaEncerrada
				""";

		return Optional.ofNullable(namedParameterJdbcTemplate.queryForObject(sql, params, Long.class)).orElse(0L);
	}

	@Override
	public List<CompanyMemberDto> findCompanyMembers(UUID organizationId, Set<UserRole> roles) {

		String separadorCodigosNivelAcesso = ",";
		String semNiveisAcesso = "";
		String contaEncerrada = UserStatus.CLOSED.name();
		List<String> niveisAcessoDaEmpresa = roles.stream().map(Enum::name).sorted().toList();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("organizationId", organizationId)
				.addValue("separadorCodigosNivelAcesso", separadorCodigosNivelAcesso)
				.addValue("semNiveisAcesso", semNiveisAcesso)
				.addValue("contaEncerrada", contaEncerrada)
				.addValue("niveisAcessoDaEmpresa", niveisAcessoDaEmpresa);

		String sql = """
				SELECT
				    usr.id id,
				    usr.name name,
				    usr.email email,
				    COALESCE((
				        SELECT STRING_AGG(rol.role, :separadorCodigosNivelAcesso ORDER BY rol.role)
				        FROM user_role rol
				        WHERE rol.user_id = usr.id
				    ), :semNiveisAcesso) roles,
				    usr.status status,
				    usr.last_login_at lastLoginAt,
				    usr.created_at createdAt
				FROM "user" usr
				WHERE usr.organization_id = :organizationId
				    AND usr.status <> :contaEncerrada
				    AND EXISTS (SELECT 1 FROM user_role flt WHERE flt.user_id = usr.id AND flt.role IN (:niveisAcessoDaEmpresa))
				ORDER BY usr.name, usr.id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(CompanyMemberDto.class));
	}

	@Override
	public long countActiveWithRole(UUID organizationId, UserRole role) {

		String contaAtiva = UserStatus.ACTIVE.name();
		String codigoNivelAcesso = role.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("organizationId", organizationId)
				.addValue("contaAtiva", contaAtiva)
				.addValue("codigoNivelAcesso", codigoNivelAcesso);

		String sql = """
				SELECT COUNT(*)
				FROM "user" usr
				INNER JOIN user_role rol ON rol.user_id = usr.id
				WHERE usr.organization_id = :organizationId
				    AND usr.status = :contaAtiva
				    AND rol.role = :codigoNivelAcesso
				""";

		return Optional.ofNullable(namedParameterJdbcTemplate.queryForObject(sql, params, Long.class)).orElse(0L);
	}

	@Override
	public boolean hasCampaignsInProgress(UUID userId, UUID organizationId, boolean wholeOrganization) {

		List<String> participacoesEmCurso = List.of("RESERVED", "AWAITING_CONFIRMATION", "CONFIRMED", "FINAL_CONFIRMED", "INSTALLED", "ACTIVE", "INCIDENT");
		List<String> campanhasADecorrer = List.of("PUBLISHED", "OPEN", "FILLED", "INSTALLING", "ACTIVE", "REMOVING");

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("userId", userId)
				.addValue("organizationId", organizationId)
				.addValue("contaInteira", wholeOrganization)
				.addValue("participacoesEmCurso", participacoesEmCurso)
				.addValue("campanhasADecorrer", campanhasADecorrer);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM campaign_vehicle cve
				    WHERE cve.status IN (:participacoesEmCurso)
				        AND (cve.driver_id = :userId OR (:contaInteira AND cve.organization_id = :organizationId))
				) OR (:contaInteira AND EXISTS (
				    SELECT 1
				    FROM campaign cmp
				    WHERE cmp.status IN (:campanhasADecorrer)
				        AND (cmp.agency_org_id = :organizationId OR cmp.advertiser_org_id = :organizationId)
				))
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

	@Override
	public boolean hasPendingPayments(UUID organizationId) {

		List<String> pagamentosFechados = List.of("PAID", "REJECTED");
		String recebimentoPago = "PAID";
		String campanhaCancelada = "CANCELLED";

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("organizationId", organizationId)
				.addValue("pagamentosFechados", pagamentosFechados)
				.addValue("recebimentoPago", recebimentoPago)
				.addValue("campanhaCancelada", campanhaCancelada);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM payout_request pay
				    WHERE pay.beneficiary_org_id = :organizationId
				        AND pay.status NOT IN (:pagamentosFechados)
				) OR EXISTS (
				    SELECT 1
				    FROM receivable rec
				    INNER JOIN campaign cmp ON cmp.id = rec.campaign_id
				    WHERE (rec.from_org_id = :organizationId OR rec.to_org_id = :organizationId)
				        AND rec.status <> :recebimentoPago
				        AND cmp.status <> :campanhaCancelada
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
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

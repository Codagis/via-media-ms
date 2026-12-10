package com.br.backend.viamedia.identity.repository;

import com.br.backend.viamedia.identity.dto.AuthenticatedUserDto;
import com.br.backend.viamedia.identity.dto.UserProfileDto;
import com.br.backend.viamedia.identity.dto.UserSearchFilter;
import com.br.backend.viamedia.identity.dto.UserSummaryDto;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.enums.AccountApproval;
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

package com.br.backend.viamedia.organization.repository;

import com.br.backend.viamedia.document.enums.DocumentOwnerType;
import com.br.backend.viamedia.document.enums.DocumentStatus;
import com.br.backend.viamedia.organization.dto.AccountRequirementRowDto;
import com.br.backend.viamedia.organization.dto.AgencyClientDto;
import com.br.backend.viamedia.organization.dto.AgencyClientFilter;
import com.br.backend.viamedia.organization.dto.AgencyInstallerDto;
import com.br.backend.viamedia.organization.dto.CompanyDto;
import com.br.backend.viamedia.organization.dto.InstallerLookupDto;
import com.br.backend.viamedia.organization.dto.OrganizationSummaryDto;
import com.br.backend.viamedia.organization.enums.AccountApproval;
import com.br.backend.viamedia.organization.enums.AccountRequirement;
import com.br.backend.viamedia.organization.enums.IbanRequestStatus;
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
	public Optional<CompanyDto> findCompany(UUID organizationId) {

		String contaRecusada = AccountApproval.REJECTED.name();
		Integer letrasPais = 2;
		String mascaraIban = "•••• ";
		Integer algarismosVisiveis = 4;

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("organizationId", organizationId)
				.addValue("contaRecusada", contaRecusada)
				.addValue("letrasPais", letrasPais)
				.addValue("mascaraIban", mascaraIban)
				.addValue("algarismosVisiveis", algarismosVisiveis);

		String sql = """
				SELECT
				    org.id id,
				    org.type type,
				    org.name name,
				    org.nif taxNumber,
				    org.email email,
				    org.address address,
				    org.postal_code postalCode,
				    org.district district,
				    org.municipality municipality,
				    org.manager_name managerName,
				    org.manager_email managerEmail,
				    org.manager_phone managerPhone,
				    org.approval approval,
				    CASE WHEN org.approval = :contaRecusada THEN org.approval_note END approvalNote,
				    CASE WHEN org.iban IS NOT NULL THEN CONCAT(LEFT(org.iban, :letrasPais), :mascaraIban, RIGHT(org.iban, :algarismosVisiveis)) END iban,
				    org.created_at createdAt
				FROM organization org
				WHERE org.id = :organizationId
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(CompanyDto.class)).stream().findFirst();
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

	@Override
	public List<AccountRequirementRowDto> findPendingRequirements(UUID organizationId) {

		String agencia = OrganizationType.AGENCY.name();
		String anunciante = OrganizationType.ADVERTISER.name();
		String frota = OrganizationType.FLEET.name();
		String independente = OrganizationType.INDEPENDENT.name();
		List<String> tiposQueRecebemPagamentos = List.of(frota, independente);
		String certidaoPermanente = AccountRequirement.COMPANY_CERTIFICATE.name();
		String documentoGerente = AccountRequirement.MANAGER_ID.name();
		String cartaoCidadao = AccountRequirement.CITIZEN_CARD.name();
		String certificadoMatricula = AccountRequirement.VEHICLE_REGISTRATION.name();
		String iban = AccountRequirement.IBAN.name();
		String comprovativoIban = AccountRequirement.IBAN_PROOF.name();
		String donoVeiculo = DocumentOwnerType.VEHICLE.name();
		List<String> documentosEmVigor = List.of(DocumentStatus.UPLOADED.name(), DocumentStatus.VERIFYING.name(), DocumentStatus.MANUAL_REVIEW.name(),
				DocumentStatus.APPROVED.name());
		String documentoRecusado = DocumentStatus.REJECTED.name();
		String pedidoIbanPendente = IbanRequestStatus.PENDING.name();
		String pedidoIbanRecusado = IbanRequestStatus.REJECTED.name();
		Integer apenasMaisRecente = 1;
		Integer grupoIban = 1;
		Integer grupoDocumentosConta = 2;
		Integer grupoVeiculos = 3;
		Integer primeiro = 1;
		Integer segundo = 2;

		MapSqlParameterSource params = new MapSqlParameterSource();
		params.addValue("organizationId", organizationId);
		params.addValue("agencia", agencia);
		params.addValue("anunciante", anunciante);
		params.addValue("frota", frota);
		params.addValue("independente", independente);
		params.addValue("tiposQueRecebemPagamentos", tiposQueRecebemPagamentos);
		params.addValue("certidaoPermanente", certidaoPermanente);
		params.addValue("documentoGerente", documentoGerente);
		params.addValue("cartaoCidadao", cartaoCidadao);
		params.addValue("certificadoMatricula", certificadoMatricula);
		params.addValue("iban", iban);
		params.addValue("comprovativoIban", comprovativoIban);
		params.addValue("donoVeiculo", donoVeiculo);
		params.addValue("documentosEmVigor", documentosEmVigor);
		params.addValue("documentoRecusado", documentoRecusado);
		params.addValue("pedidoIbanPendente", pedidoIbanPendente);
		params.addValue("pedidoIbanRecusado", pedidoIbanRecusado);
		params.addValue("apenasMaisRecente", apenasMaisRecente);
		params.addValue("grupoIban", grupoIban);
		params.addValue("grupoDocumentosConta", grupoDocumentosConta);
		params.addValue("grupoVeiculos", grupoVeiculos);
		params.addValue("primeiro", primeiro);
		params.addValue("segundo", segundo);

		String sql = """
				SELECT
				    CAST(:iban AS varchar) requirement,
				    CAST(NULL AS uuid) vehicleId,
				    CAST(NULL AS varchar) plate,
				    (
				        SELECT ibr.note
				        FROM iban_request ibr
				        WHERE ibr.organization_id = org.id
				          AND ibr.status = :pedidoIbanRecusado
				        ORDER BY ibr.created_at DESC
				        LIMIT :apenasMaisRecente
				    ) rejectionNote,
				    :grupoIban sortGroup,
				    :primeiro sortOrder
				FROM organization org
				WHERE org.id = :organizationId
				  AND org.type IN (:tiposQueRecebemPagamentos)
				  AND org.iban IS NULL
				  AND NOT EXISTS (
				      SELECT 1
				      FROM iban_request ibr
				      WHERE ibr.organization_id = org.id
				        AND ibr.status = :pedidoIbanPendente
				  )
				UNION ALL
				SELECT
				    CAST(:comprovativoIban AS varchar),
				    CAST(NULL AS uuid),
				    CAST(NULL AS varchar),
				    CAST(NULL AS varchar),
				    :grupoIban,
				    :segundo
				FROM iban_request ibr
				WHERE ibr.organization_id = :organizationId
				  AND ibr.status = :pedidoIbanPendente
				  AND ibr.proof_file_id IS NULL
				UNION ALL
				SELECT
				    req.kind,
				    CAST(NULL AS uuid),
				    CAST(NULL AS varchar),
				    (
				        SELECT doc.review_note
				        FROM document doc
				        WHERE doc.organization_id = org.id
				          AND doc.kind = req.kind
				          AND doc.owner_type <> :donoVeiculo
				          AND doc.status = :documentoRecusado
				        ORDER BY doc.created_at DESC
				        LIMIT :apenasMaisRecente
				    ),
				    :grupoDocumentosConta,
				    req.sort_order
				FROM organization org
				INNER JOIN (
				    VALUES
				        (CAST(:agencia AS varchar), CAST(:certidaoPermanente AS varchar), :primeiro),
				        (CAST(:agencia AS varchar), CAST(:documentoGerente AS varchar), :segundo),
				        (CAST(:anunciante AS varchar), CAST(:certidaoPermanente AS varchar), :primeiro),
				        (CAST(:anunciante AS varchar), CAST(:documentoGerente AS varchar), :segundo),
				        (CAST(:frota AS varchar), CAST(:certidaoPermanente AS varchar), :primeiro),
				        (CAST(:frota AS varchar), CAST(:documentoGerente AS varchar), :segundo),
				        (CAST(:independente AS varchar), CAST(:cartaoCidadao AS varchar), :primeiro)
				) req (organization_type, kind, sort_order) ON req.organization_type = org.type
				WHERE org.id = :organizationId
				  AND NOT EXISTS (
				      SELECT 1
				      FROM document doc
				      WHERE doc.organization_id = org.id
				        AND doc.kind = req.kind
				        AND doc.owner_type <> :donoVeiculo
				        AND doc.status IN (:documentosEmVigor)
				  )
				UNION ALL
				SELECT
				    CAST(:certificadoMatricula AS varchar),
				    veh.id,
				    veh.plate,
				    (
				        SELECT doc.review_note
				        FROM document doc
				        WHERE doc.owner_type = :donoVeiculo
				          AND doc.owner_id = veh.id
				          AND doc.kind = :certificadoMatricula
				          AND doc.status = :documentoRecusado
				        ORDER BY doc.created_at DESC
				        LIMIT :apenasMaisRecente
				    ),
				    :grupoVeiculos,
				    :primeiro
				FROM vehicle veh
				WHERE veh.owner_org_id = :organizationId
				  AND NOT EXISTS (
				      SELECT 1
				      FROM document doc
				      WHERE doc.owner_type = :donoVeiculo
				        AND doc.owner_id = veh.id
				        AND doc.kind = :certificadoMatricula
				        AND doc.status IN (:documentosEmVigor)
				  )
				ORDER BY sortGroup, sortOrder, plate
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(AccountRequirementRowDto.class));
	}

	@Override
	public Page<AgencyClientDto> findAgencyClients(UUID agencyOrgId, AgencyClientFilter filter, Pageable pageable) {

		String caractereEscapeLike = "\\";
		String padraoTexto = padraoContem(filter.text(), caractereEscapeLike);
		String estadoFiltrado = Optional.ofNullable(filter.approval()).map(Enum::name).orElse(null);
		int quantidadeMaxima = pageable.getPageSize();
		long linhasIgnoradas = pageable.getOffset();

		MapSqlParameterSource params = clientParams(agencyOrgId)
				.addValue("padraoTexto", padraoTexto, Types.VARCHAR)
				.addValue("caractereEscapeLike", caractereEscapeLike)
				.addValue("estadoFiltrado", estadoFiltrado, Types.VARCHAR)
				.addValue("quantidadeMaxima", quantidadeMaxima)
				.addValue("linhasIgnoradas", linhasIgnoradas);

		String filtros = """
				FROM organization org
				WHERE org.type = :anunciante
				  AND org.agency_org_id = :agenciaId
				  AND (CAST(:estadoFiltrado AS varchar) IS NULL OR org.approval = :estadoFiltrado)
				  AND (
				      CAST(:padraoTexto AS varchar) IS NULL
				      OR org.name ILIKE :padraoTexto ESCAPE :caractereEscapeLike
				      OR org.nif ILIKE :padraoTexto ESCAPE :caractereEscapeLike
				      OR org.email ILIKE :padraoTexto ESCAPE :caractereEscapeLike
				  )
				""";

		String sql = """
				%s
				%s
				ORDER BY lower(org.name), org.id
				LIMIT :quantidadeMaxima OFFSET :linhasIgnoradas
				""".formatted(clientColumns(), filtros);

		String sqlTotal = """
				SELECT COUNT(*)
				%s
				""".formatted(filtros);

		List<AgencyClientDto> pagina = namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(AgencyClientDto.class));
		Long total = namedParameterJdbcTemplate.queryForObject(sqlTotal, params, Long.class);
		return new PageImpl<>(pagina, pageable, total);
	}

	@Override
	public Optional<AgencyClientDto> findAgencyClient(UUID agencyOrgId, UUID clientId) {

		MapSqlParameterSource params = clientParams(agencyOrgId)
				.addValue("clienteId", clientId);

		String sql = """
				%s
				FROM organization org
				WHERE org.id = :clienteId
				  AND org.type = :anunciante
				  AND org.agency_org_id = :agenciaId
				""".formatted(clientColumns());

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(AgencyClientDto.class)).stream().findFirst();
	}

	@Override
	public boolean existsAgencyClientTaxNumber(UUID agencyOrgId, String taxNumber) {

		String anunciante = OrganizationType.ADVERTISER.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("anunciante", anunciante)
				.addValue("agenciaId", agencyOrgId)
				.addValue("nif", taxNumber);

		String sql = """
				SELECT EXISTS (
				    SELECT 1
				    FROM organization org
				    WHERE org.type = :anunciante
				      AND org.agency_org_id = :agenciaId
				      AND org.nif = :nif
				)
				""";

		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql, params, Boolean.class));
	}

	private static MapSqlParameterSource clientParams(UUID agencyOrgId) {

		String anunciante = OrganizationType.ADVERTISER.name();
		String contaRecusada = AccountApproval.REJECTED.name();

		return new MapSqlParameterSource()
				.addValue("anunciante", anunciante)
				.addValue("contaRecusada", contaRecusada)
				.addValue("agenciaId", agencyOrgId);
	}

	private static String clientColumns() {
		return """
				SELECT
				    org.id id,
				    org.name name,
				    org.nif nif,
				    org.email email,
				    org.address address,
				    org.postal_code postalCode,
				    org.district district,
				    org.municipality municipality,
				    org.manager_name managerName,
				    org.manager_email managerEmail,
				    org.manager_phone managerPhone,
				    org.approval approval,
				    CASE WHEN org.approval = :contaRecusada THEN org.approval_note END approvalNote,
				    (SELECT COUNT(*) FROM campaign cmp WHERE cmp.advertiser_org_id = org.id AND cmp.agency_org_id = org.agency_org_id) campaigns,
				    org.created_at createdAt
				""";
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

	@Override
	public List<AgencyInstallerDto> findAgencyInstallers(UUID agencyOrgId) {

		String empresaInstaladora = OrganizationType.INSTALLER_COMPANY.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("empresaInstaladora", empresaInstaladora)
				.addValue("agenciaId", agencyOrgId);

		String sql = """
				SELECT
				    org.id id,
				    org.name name,
				    org.nif nif,
				    org.email email,
				    org.manager_name managerName,
				    org.manager_phone managerPhone,
				    org.approval approval
				FROM organization org
				JOIN organization_installer ois ON ois.installer_org_id = org.id
				WHERE org.type = :empresaInstaladora
				  AND ois.agency_org_id = :agenciaId
				ORDER BY lower(org.name), org.id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(AgencyInstallerDto.class));
	}

	@Override
	public Optional<InstallerLookupDto> findInstallerByTaxNumber(UUID agencyOrgId, String taxNumber) {

		String empresaInstaladora = OrganizationType.INSTALLER_COMPANY.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("empresaInstaladora", empresaInstaladora)
				.addValue("agenciaId", agencyOrgId)
				.addValue("nif", taxNumber);

		String sql = """
				SELECT
				    org.id id,
				    org.name name,
				    EXISTS (
				        SELECT 1
				        FROM organization_installer ois
				        WHERE ois.installer_org_id = org.id
				          AND ois.agency_org_id = :agenciaId
				    ) linked
				FROM organization org
				WHERE org.type = :empresaInstaladora
				  AND org.nif = :nif
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(InstallerLookupDto.class)).stream().findFirst();
	}

}

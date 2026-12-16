package com.br.backend.viamedia.campaign.repository;

import com.br.backend.viamedia.campaign.dto.CampaignEventRowDto;
import com.br.backend.viamedia.campaign.dto.CampaignVehicleRowDto;
import com.br.backend.viamedia.campaign.dto.DamageRowDto;
import com.br.backend.viamedia.campaign.dto.IncidentRowDto;
import com.br.backend.viamedia.campaign.dto.KmByDayRowDto;
import com.br.backend.viamedia.campaign.dto.KmByMunicipalityRowDto;
import com.br.backend.viamedia.campaign.dto.KmByPlateRowDto;
import com.br.backend.viamedia.campaign.dto.ParticipantRecipientRowDto;
import com.br.backend.viamedia.campaign.dto.ParticipationRowDto;
import com.br.backend.viamedia.campaign.dto.PhotoRowDto;
import com.br.backend.viamedia.campaign.dto.ReceiptRowDto;
import com.br.backend.viamedia.campaign.dto.ReportVehicleRowDto;
import com.br.backend.viamedia.campaign.dto.VehiclePositionRowDto;
import com.br.backend.viamedia.campaign.dto.ZoneSlotsRowDto;
import com.br.backend.viamedia.campaign.enums.CampaignVehicleStatus;
import com.br.backend.viamedia.campaign.enums.IncidentStatus;
import com.br.backend.viamedia.campaign.enums.OfferStatus;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.enums.UserStatus;
import com.br.backend.viamedia.installation.enums.PhotoKind;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementação em SQL nativo das consultas de {@link CampaignVehicleCustomRepository}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Repository
@RequiredArgsConstructor
public class CampaignVehicleRepositoryImpl implements CampaignVehicleCustomRepository {

	private static final String ZONE_LABEL = """
			COALESCE(czn.municipality || ' (' || czn.district || ')', czn.district, :zonaNacional)""";

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	@Override
	public List<ZoneSlotsRowDto> findZoneSlots(UUID campaignId) {

		List<String> estadosQueOcupamVaga = names(Set.of(CampaignVehicleStatus.RESERVED, CampaignVehicleStatus.AWAITING_CONFIRMATION,
				CampaignVehicleStatus.CONFIRMED, CampaignVehicleStatus.FINAL_CONFIRMED, CampaignVehicleStatus.INSTALLED, CampaignVehicleStatus.ACTIVE,
				CampaignVehicleStatus.INCIDENT));
		List<String> estadosConfirmados = names(Set.of(CampaignVehicleStatus.CONFIRMED, CampaignVehicleStatus.FINAL_CONFIRMED,
				CampaignVehicleStatus.INSTALLED, CampaignVehicleStatus.ACTIVE, CampaignVehicleStatus.INCIDENT, CampaignVehicleStatus.REMOVED,
				CampaignVehicleStatus.COMPLETED));
		List<String> estadosPorInstalar = names(Set.of(CampaignVehicleStatus.RESERVED, CampaignVehicleStatus.AWAITING_CONFIRMATION,
				CampaignVehicleStatus.CONFIRMED, CampaignVehicleStatus.FINAL_CONFIRMED));
		String estadoAtivo = CampaignVehicleStatus.ACTIVE.name();
		String estadoFaltou = CampaignVehicleStatus.NO_SHOW.name();
		String estadoLibertado = CampaignVehicleStatus.RELEASED.name();
		String zonaNacional = "Nacional";

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("estadosQueOcupamVaga", estadosQueOcupamVaga)
				.addValue("estadosConfirmados", estadosConfirmados)
				.addValue("estadosPorInstalar", estadosPorInstalar)
				.addValue("estadoAtivo", estadoAtivo)
				.addValue("estadoFaltou", estadoFaltou)
				.addValue("estadoLibertado", estadoLibertado)
				.addValue("zonaNacional", zonaNacional);

		String sql = """
				SELECT
				    czn.id zoneId,
				    czn.scope scope,
				    czn.district district,
				    czn.municipality municipality,
				    %s label,
				    czn.vehicles contracted,
				    COUNT(cvh.id) FILTER (WHERE cvh.status IN (:estadosQueOcupamVaga)) reserved,
				    COUNT(cvh.id) FILTER (WHERE cvh.status IN (:estadosConfirmados)) confirmed,
				    COUNT(cvh.id) FILTER (WHERE cvh.installed_at IS NOT NULL) installed,
				    COUNT(cvh.id) FILTER (WHERE cvh.status = :estadoAtivo) active,
				    COUNT(cvh.id) FILTER (WHERE cvh.status IN (:estadosPorInstalar)) pending,
				    COUNT(cvh.id) FILTER (WHERE cvh.status = :estadoFaltou) noShows,
				    COUNT(cvh.id) FILTER (WHERE cvh.status = :estadoLibertado) released
				FROM campaign_zone czn
				LEFT JOIN campaign_vehicle cvh ON cvh.zone_id = czn.id
				WHERE czn.campaign_id = :campanhaId
				GROUP BY czn.id
				ORDER BY czn.district NULLS FIRST, czn.municipality NULLS FIRST
				""".formatted(ZONE_LABEL);

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(ZoneSlotsRowDto.class));
	}

	@Override
	public ParticipationRowDto findParticipation(UUID campaignId) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId);

		String sql = """
				SELECT
				    CAST(NULL AS integer) notified,
				    (SELECT COUNT(DISTINCT ofr.organization_id) FROM offer ofr WHERE ofr.campaign_id = :campanhaId) offered,
				    (SELECT COUNT(DISTINCT ofr.organization_id) FROM offer ofr WHERE ofr.campaign_id = :campanhaId AND ofr.accepted_at IS NOT NULL) accepted,
				    (SELECT COUNT(DISTINCT cvh.organization_id) FROM campaign_vehicle cvh WHERE cvh.campaign_id = :campanhaId) assigned
				""";

		return namedParameterJdbcTemplate.queryForObject(sql, params, new BeanPropertyRowMapper<>(ParticipationRowDto.class));
	}

	@Override
	public List<String> findUnconfirmedPlates(UUID campaignId) {

		String estadoAguardaConfirmacao = CampaignVehicleStatus.AWAITING_CONFIRMATION.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("estadoAguardaConfirmacao", estadoAguardaConfirmacao);

		String sql = """
				SELECT cvh.plate
				FROM campaign_vehicle cvh
				WHERE cvh.campaign_id = :campanhaId
				  AND cvh.status = :estadoAguardaConfirmacao
				ORDER BY cvh.confirmation_requested_at NULLS LAST, cvh.plate
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, String.class);
	}

	@Override
	public List<KmByDayRowDto> findKmByDay(UUID campaignId) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId);

		String sql = """
				SELECT
				    kmd.day "date",
				    SUM(kmd.km) km
				FROM campaign_vehicle_km_daily kmd
				INNER JOIN campaign_vehicle cvh ON cvh.id = kmd.campaign_vehicle_id
				WHERE cvh.campaign_id = :campanhaId
				GROUP BY kmd.day
				ORDER BY kmd.day
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(KmByDayRowDto.class));
	}

	@Override
	public List<KmByPlateRowDto> findKmByPlate(UUID campaignId) {

		List<String> tiposDeFotoDeInstalacao = names(Set.of(PhotoKind.PRE_INSTALL, PhotoKind.POST_INSTALL));

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("tiposDeFotoDeInstalacao", tiposDeFotoDeInstalacao);

		String sql = """
				SELECT
				    cvh.id campaignVehicleId,
				    cvh.plate plate,
				    cvh.km_total km,
				    cvh.installed_at installedAt,
				    (SELECT COUNT(*) FROM photo pho WHERE pho.campaign_vehicle_id = cvh.id AND pho.kind IN (:tiposDeFotoDeInstalacao)) photos
				FROM campaign_vehicle cvh
				WHERE cvh.campaign_id = :campanhaId
				  AND cvh.installed_at IS NOT NULL
				ORDER BY cvh.km_total DESC, cvh.plate
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(KmByPlateRowDto.class));
	}

	@Override
	public List<DamageRowDto> findDamages(UUID campaignId) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId);

		String sql = """
				SELECT
				    dmg.id id,
				    cvh.plate plate,
				    dmg.note note,
				    pho.file_id photoFileId,
				    dmg.created_at at,
				    usr.name recordedBy
				FROM damage_record dmg
				INNER JOIN campaign_vehicle cvh ON cvh.id = dmg.campaign_vehicle_id
				INNER JOIN photo pho ON pho.id = dmg.photo_id
				INNER JOIN "user" usr ON usr.id = dmg.recorded_by
				WHERE cvh.campaign_id = :campanhaId
				ORDER BY dmg.created_at DESC, dmg.id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(DamageRowDto.class));
	}

	@Override
	public List<IncidentRowDto> findIncidents(UUID campaignId) {

		String estadoAberto = IncidentStatus.OPEN.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("estadoAberto", estadoAberto);

		String sql = """
				SELECT
				    inc.id id,
				    cvh.id campaignVehicleId,
				    cvh.plate plate,
				    inc.type type,
				    inc.status status,
				    inc.created_at openedAt,
				    inc.resolved_at resolvedAt
				FROM incident inc
				INNER JOIN campaign_vehicle cvh ON cvh.id = inc.campaign_vehicle_id
				WHERE cvh.campaign_id = :campanhaId
				ORDER BY inc.status = :estadoAberto DESC, inc.created_at DESC, inc.id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(IncidentRowDto.class));
	}

	@Override
	public List<CampaignEventRowDto> findEvents(UUID campaignId, int limit) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("quantidadeMaxima", limit);

		String sql = """
				SELECT
				    dev.created_at at,
				    dev.type type,
				    dev.message message
				FROM domain_event dev
				WHERE dev.campaign_id = :campanhaId
				ORDER BY dev.created_at DESC, dev.id
				LIMIT :quantidadeMaxima
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(CampaignEventRowDto.class));
	}

	@Override
	public List<ReceiptRowDto> findReceipts(UUID campaignId) {

		String tipoFrota = OrganizationType.FLEET.name();
		String nomeDoIndependente = "Motorista independente";
		String prefixoDoFicheiro = "recibo-";
		String separador = "-";
		String extensaoDoNome = "\\.[A-Za-z0-9]+$";
		int caracteresDaReferencia = 8;

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("tipoFrota", tipoFrota)
				.addValue("nomeDoIndependente", nomeDoIndependente)
				.addValue("prefixoDoFicheiro", prefixoDoFicheiro)
				.addValue("separador", separador)
				.addValue("extensaoDoNome", extensaoDoNome)
				.addValue("caracteresDaReferencia", caracteresDaReferencia);

		String sql = """
				SELECT
				    prq.id payoutId,
				    prq.installment installment,
				    CASE WHEN org.type = :tipoFrota THEN org.name ELSE :nomeDoIndependente END beneficiaryName,
				    :prefixoDoFicheiro || prq.installment || :separador || LEFT(CAST(prq.id AS text), :caracteresDaReferencia)
				        || COALESCE(SUBSTRING(sfl.original_name FROM :extensaoDoNome), '') fileName,
				    prq.invoice_amount amount,
				    prq.invoice_uploaded_at uploadedAt,
				    prq.status status,
				    prq.invoice_file_id fileId
				FROM payout_request prq
				INNER JOIN organization org ON org.id = prq.beneficiary_org_id
				INNER JOIN stored_file sfl ON sfl.id = prq.invoice_file_id
				WHERE prq.campaign_id = :campanhaId
				ORDER BY prq.invoice_uploaded_at NULLS LAST, prq.installment, prq.id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(ReceiptRowDto.class));
	}

	@Override
	public List<CampaignVehicleRowDto> findRows(UUID campaignId, Set<CampaignVehicleStatus> statuses, String plate) {

		String separadorEstados = ",";
		String caractereEscapeLike = "\\";
		String estadosFiltrados = Optional.of(statuses)
				.filter(estados -> !estados.isEmpty())
				.map(estados -> estados.stream().map(Enum::name).sorted().collect(Collectors.joining(separadorEstados)))
				.orElse(null);
		String padraoMatricula = Optional.ofNullable(plate)
				.map(texto -> "%" + texto.replace(caractereEscapeLike, caractereEscapeLike + caractereEscapeLike)
						.replace("%", caractereEscapeLike + "%").replace("_", caractereEscapeLike + "_") + "%")
				.orElse(null);

		MapSqlParameterSource params = rowParams(campaignId)
				.addValue("veiculoId", null, Types.OTHER)
				.addValue("estadosFiltrados", estadosFiltrados, Types.VARCHAR)
				.addValue("separadorEstados", separadorEstados)
				.addValue("padraoMatricula", padraoMatricula, Types.VARCHAR)
				.addValue("caractereEscapeLike", caractereEscapeLike);

		return namedParameterJdbcTemplate.query(rowSql(), params, new BeanPropertyRowMapper<>(CampaignVehicleRowDto.class));
	}

	@Override
	public Optional<CampaignVehicleRowDto> findRow(UUID campaignId, UUID campaignVehicleId) {

		String caractereEscapeLike = "\\";

		MapSqlParameterSource params = rowParams(campaignId)
				.addValue("veiculoId", campaignVehicleId, Types.OTHER)
				.addValue("estadosFiltrados", null, Types.VARCHAR)
				.addValue("separadorEstados", ",")
				.addValue("padraoMatricula", null, Types.VARCHAR)
				.addValue("caractereEscapeLike", caractereEscapeLike);

		return namedParameterJdbcTemplate.query(rowSql(), params, new BeanPropertyRowMapper<>(CampaignVehicleRowDto.class)).stream().findFirst();
	}

	@Override
	public List<PhotoRowDto> findPhotos(UUID campaignId, String plate) {

		List<String> tiposVisiveis = names(Set.of(PhotoKind.PRE_INSTALL, PhotoKind.POST_INSTALL, PhotoKind.PRE_REMOVAL, PhotoKind.POST_REMOVAL));

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("matricula", plate)
				.addValue("tiposVisiveis", tiposVisiveis);

		String sql = """
				SELECT
				    pho.id id,
				    pho.campaign_vehicle_id campaignVehicleId,
				    pho.kind kind,
				    pho.angle angle,
				    pho.file_id fileId,
				    pho.sha256 sha256,
				    pho.captured_at capturedAt,
				    pho.created_at receivedAt,
				    pho.flagged flagged
				FROM photo pho
				INNER JOIN campaign_vehicle cvh ON cvh.id = pho.campaign_vehicle_id
				WHERE cvh.campaign_id = :campanhaId
				  AND cvh.plate = :matricula
				  AND pho.kind IN (:tiposVisiveis)
				ORDER BY pho.captured_at, pho.id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PhotoRowDto.class));
	}

	@Override
	public List<VehiclePositionRowDto> findDelayedPositions(UUID campaignId, Instant recordedUntil) {

		String estadoAtivo = CampaignVehicleStatus.ACTIVE.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("estadoAtivo", estadoAtivo)
				.addValue("registadoAte", Timestamp.from(recordedUntil));

		String sql = """
				SELECT DISTINCT ON (gps.campaign_vehicle_id)
				    cvh.id campaignVehicleId,
				    cvh.plate plate,
				    cvh.category category,
				    cvh.km_total kmTotal,
				    gps.latitude lat,
				    gps.longitude lng,
				    gps.recorded_at at
				FROM campaign_vehicle cvh
				INNER JOIN gps_point gps ON gps.campaign_vehicle_id = cvh.id
				WHERE cvh.campaign_id = :campanhaId
				  AND cvh.status = :estadoAtivo
				  AND gps.accepted
				  AND gps.recorded_at <= :registadoAte
				ORDER BY gps.campaign_vehicle_id, gps.recorded_at DESC
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(VehiclePositionRowDto.class));
	}

	@Override
	public List<ParticipantRecipientRowDto> findParticipantRecipients(UUID campaignId, UUID organizationId) {

		List<String> ofertasEmVigor = names(Set.of(OfferStatus.PLEDGED, OfferStatus.ACCEPTED, OfferStatus.VEHICLES_ASSIGNED));
		String papelGestorFrota = UserRole.FLEET_MANAGER.name();
		String papelIndependente = UserRole.INDEPENDENT_DRIVER.name();
		String areaFrota = "/fleet";
		String areaMotorista = "/driver";
		String utilizadorAtivo = UserStatus.ACTIVE.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("contaId", organizationId, Types.OTHER)
				.addValue("ofertasEmVigor", ofertasEmVigor)
				.addValue("papelGestorFrota", papelGestorFrota)
				.addValue("papelIndependente", papelIndependente)
				.addValue("areaFrota", areaFrota)
				.addValue("areaMotorista", areaMotorista)
				.addValue("utilizadorAtivo", utilizadorAtivo);

		String sql = """
				SELECT
				    usr.id userId,
				    CASE WHEN BOOL_OR(rol.role = :papelGestorFrota) THEN :areaFrota ELSE :areaMotorista END area
				FROM "user" usr
				INNER JOIN user_role rol ON rol.user_id = usr.id AND rol.role IN (:papelGestorFrota, :papelIndependente)
				WHERE usr.status = :utilizadorAtivo
				  AND (CAST(:contaId AS uuid) IS NULL OR usr.organization_id = :contaId)
				  AND (
				      usr.organization_id IN (SELECT ofr.organization_id FROM offer ofr WHERE ofr.campaign_id = :campanhaId AND ofr.status IN (:ofertasEmVigor))
				      OR usr.organization_id IN (SELECT cvh.organization_id FROM campaign_vehicle cvh WHERE cvh.campaign_id = :campanhaId)
				  )
				GROUP BY usr.id
				ORDER BY usr.id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(ParticipantRecipientRowDto.class));
	}

	@Override
	public List<ReportVehicleRowDto> findReportVehicles(UUID campaignId) {

		String zonaNacional = "Nacional";

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("zonaNacional", zonaNacional);

		String sql = """
				SELECT
				    cvh.id campaignVehicleId,
				    cvh.plate plate,
				    cvh.category category,
				    %s zone,
				    cvh.status status,
				    cvh.installed_at installedAt,
				    cvh.removed_at removedAt,
				    cvh.km_total km
				FROM campaign_vehicle cvh
				INNER JOIN campaign_zone czn ON czn.id = cvh.zone_id
				WHERE cvh.campaign_id = :campanhaId
				  AND cvh.installed_at IS NOT NULL
				ORDER BY cvh.plate, cvh.id
				""".formatted(ZONE_LABEL);

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(ReportVehicleRowDto.class));
	}

	@Override
	public List<PhotoRowDto> findInstallationPhotos(UUID campaignId) {

		String tipoFotoDeInstalacao = PhotoKind.POST_INSTALL.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("tipoFotoDeInstalacao", tipoFotoDeInstalacao);

		String sql = """
				SELECT
				    pho.id id,
				    pho.campaign_vehicle_id campaignVehicleId,
				    pho.kind kind,
				    pho.angle angle,
				    pho.file_id fileId,
				    pho.sha256 sha256,
				    pho.captured_at capturedAt,
				    pho.created_at receivedAt,
				    pho.flagged flagged
				FROM photo pho
				INNER JOIN campaign_vehicle cvh ON cvh.id = pho.campaign_vehicle_id
				WHERE cvh.campaign_id = :campanhaId
				  AND cvh.installed_at IS NOT NULL
				  AND pho.kind = :tipoFotoDeInstalacao
				ORDER BY pho.captured_at, pho.id
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(PhotoRowDto.class));
	}

	@Override
	public List<KmByMunicipalityRowDto> findKmByMunicipality(UUID campaignId) {

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId);

		String sql = """
				SELECT
				    kmm.municipality municipality,
				    SUM(kmm.km) km,
				    COUNT(DISTINCT kmm.campaign_vehicle_id) vehicles
				FROM campaign_vehicle_km_municipality kmm
				INNER JOIN campaign_vehicle cvh ON cvh.id = kmm.campaign_vehicle_id
				WHERE cvh.campaign_id = :campanhaId
				GROUP BY kmm.municipality
				ORDER BY SUM(kmm.km) DESC, kmm.municipality
				""";

		return namedParameterJdbcTemplate.query(sql, params, new BeanPropertyRowMapper<>(KmByMunicipalityRowDto.class));
	}

	@Override
	public List<String> findPlatesInStatus(UUID campaignId, CampaignVehicleStatus status) {

		String estadoProcurado = status.name();

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("estadoProcurado", estadoProcurado);

		String sql = """
				SELECT cvh.plate
				FROM campaign_vehicle cvh
				WHERE cvh.campaign_id = :campanhaId
				  AND cvh.status = :estadoProcurado
				ORDER BY cvh.plate
				""";

		return namedParameterJdbcTemplate.queryForList(sql, params, String.class);
	}

	private static MapSqlParameterSource rowParams(UUID campaignId) {

		String zonaNacional = "Nacional";
		String incidenteAberto = IncidentStatus.OPEN.name();

		return new MapSqlParameterSource()
				.addValue("campanhaId", campaignId)
				.addValue("zonaNacional", zonaNacional)
				.addValue("incidenteAberto", incidenteAberto);
	}

	private static String rowSql() {
		return """
				SELECT
				    cvh.id id,
				    cvh.plate plate,
				    cvh.vehicle_label vehicleLabel,
				    cvh.category category,
				    czn.id zoneId,
				    %s zone,
				    cvh.status status,
				    cvh.status_changed_at statusChangedAt,
				    cvh.by_fleet byFleet,
				    cvh.slot_date slotDate,
				    cvh.slot_time slotTime,
				    cvh.slot_location slotLocation,
				    cvh.confirmation_requested_at confirmationRequestedAt,
				    cvh.confirmation_answer confirmationAnswer,
				    cvh.confirmation_answered_at confirmationAnsweredAt,
				    cvh.installed_at installedAt,
				    cvh.removed_at removedAt,
				    cvh.km_total kmTotal,
				    EXISTS (SELECT 1 FROM incident inc WHERE inc.campaign_vehicle_id = cvh.id AND inc.status = :incidenteAberto) openIncident
				FROM campaign_vehicle cvh
				INNER JOIN campaign_zone czn ON czn.id = cvh.zone_id
				WHERE cvh.campaign_id = :campanhaId
				  AND (CAST(:veiculoId AS uuid) IS NULL OR cvh.id = :veiculoId)
				  AND (CAST(:estadosFiltrados AS varchar) IS NULL OR cvh.status = ANY(STRING_TO_ARRAY(:estadosFiltrados, :separadorEstados)))
				  AND (CAST(:padraoMatricula AS varchar) IS NULL OR cvh.plate ILIKE :padraoMatricula ESCAPE :caractereEscapeLike)
				ORDER BY czn.district NULLS FIRST, czn.municipality NULLS FIRST, cvh.plate, cvh.id
				""".formatted(ZONE_LABEL);
	}

	private static List<String> names(Set<? extends Enum<?>> values) {
		return values.stream().map(Enum::name).sorted().toList();
	}

}

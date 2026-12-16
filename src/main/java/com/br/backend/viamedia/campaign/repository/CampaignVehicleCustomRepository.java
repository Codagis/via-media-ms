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

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Consultas de leitura do painel da campanha (T-02.03) e do relatório final (T-02.04). Nenhuma devolve o nome nem o contacto dos motoristas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public interface CampaignVehicleCustomRepository {

	List<ZoneSlotsRowDto> findZoneSlots(UUID campaignId);

	ParticipationRowDto findParticipation(UUID campaignId);

	List<String> findUnconfirmedPlates(UUID campaignId);

	List<KmByDayRowDto> findKmByDay(UUID campaignId);

	List<KmByPlateRowDto> findKmByPlate(UUID campaignId);

	List<DamageRowDto> findDamages(UUID campaignId);

	List<IncidentRowDto> findIncidents(UUID campaignId);

	List<CampaignEventRowDto> findEvents(UUID campaignId, int limit);

	List<ReceiptRowDto> findReceipts(UUID campaignId);

	List<CampaignVehicleRowDto> findRows(UUID campaignId, Set<CampaignVehicleStatus> statuses, String plate);

	Optional<CampaignVehicleRowDto> findRow(UUID campaignId, UUID campaignVehicleId);

	List<PhotoRowDto> findPhotos(UUID campaignId, String plate);

	List<VehiclePositionRowDto> findDelayedPositions(UUID campaignId, Instant recordedUntil);

	List<ParticipantRecipientRowDto> findParticipantRecipients(UUID campaignId, UUID organizationId);

	List<ReportVehicleRowDto> findReportVehicles(UUID campaignId);

	List<PhotoRowDto> findInstallationPhotos(UUID campaignId);

	List<KmByMunicipalityRowDto> findKmByMunicipality(UUID campaignId);

	List<String> findPlatesInStatus(UUID campaignId, CampaignVehicleStatus status);

}

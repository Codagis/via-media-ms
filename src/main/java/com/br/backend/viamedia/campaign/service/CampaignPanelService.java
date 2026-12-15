package com.br.backend.viamedia.campaign.service;

import com.br.backend.viamedia.audit.service.DomainEventService;
import com.br.backend.viamedia.campaign.dto.CampaignDashboardDto;
import com.br.backend.viamedia.campaign.dto.CampaignDto;
import com.br.backend.viamedia.campaign.dto.CampaignVehicleRowDto;
import com.br.backend.viamedia.campaign.dto.ConfirmationSummaryDto;
import com.br.backend.viamedia.campaign.dto.DamageDto;
import com.br.backend.viamedia.campaign.dto.KmByDayRowDto;
import com.br.backend.viamedia.campaign.dto.KmByPlateRowDto;
import com.br.backend.viamedia.campaign.dto.PhotoDto;
import com.br.backend.viamedia.campaign.dto.ReceiptRowDto;
import com.br.backend.viamedia.campaign.dto.SlotsDto;
import com.br.backend.viamedia.campaign.dto.VehiclePositionRowDto;
import com.br.backend.viamedia.campaign.dto.ZoneSlotsRowDto;
import com.br.backend.viamedia.campaign.entity.Campaign;
import com.br.backend.viamedia.campaign.entity.CampaignVehicle;
import com.br.backend.viamedia.campaign.enums.CampaignStatus;
import com.br.backend.viamedia.campaign.enums.CampaignVehicleStatus;
import com.br.backend.viamedia.campaign.enums.ConfirmationAnswer;
import com.br.backend.viamedia.campaign.repository.CampaignRepository;
import com.br.backend.viamedia.campaign.repository.CampaignVehicleRepository;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.identity.enums.NotificationTopic;
import com.br.backend.viamedia.notification.service.NotificationService;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import com.br.backend.viamedia.plan.enums.PlanFeature;
import com.br.backend.viamedia.plan.repository.ServicePlanRepository;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.dto.DownloadUrlDto;
import com.br.backend.viamedia.storage.dto.StoredFileDto;
import com.br.backend.viamedia.storage.service.FileAccessService;
import com.br.backend.viamedia.storage.service.FileConfirmationService;
import com.br.backend.viamedia.storage.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Painel da campanha para a empresa de publicidade (T-02.03): o resumo (vagas por zona, funil, confirmações,
 * quilómetros, danos, incidentes, atividade, contrato e recibos), os carros, as fotos por matrícula, o mapa com uma
 * hora de atraso e as ações de cancelar a campanha e retirar um carro sem resposta. Os quilómetros e o mapa só existem
 * com a função Quilómetros no plano da conta. Nada do que devolve identifica o motorista; a campanha de outra conta
 * responde como inexistente.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Service
@RequiredArgsConstructor
public class CampaignPanelService {

	private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

	private static final String NOT_FOUND = "Campanha não encontrada.";

	private static final String KM_NOTICE = "Os quilómetros e o mapa não estão incluídos no seu plano: mude para um plano com a função Quilómetros.";

	private static final Duration POSITION_DELAY = Duration.ofHours(1);

	private static final int EVENTS_SHOWN = 50;

	private static final Set<CampaignStatus> CANCELLABLE = Set.of(CampaignStatus.DRAFT, CampaignStatus.PUBLISHED, CampaignStatus.OPEN,
			CampaignStatus.FILLED, CampaignStatus.INSTALLING);

	private static final Set<CampaignStatus> FINISHED = Set.of(CampaignStatus.COMPLETED, CampaignStatus.CANCELLED);

	private static final Set<CampaignVehicleStatus> RESERVATIONS = Set.of(CampaignVehicleStatus.RESERVED, CampaignVehicleStatus.AWAITING_CONFIRMATION,
			CampaignVehicleStatus.CONFIRMED, CampaignVehicleStatus.FINAL_CONFIRMED);

	private static final Set<CampaignVehicleStatus> ON_THE_ROAD = Set.of(CampaignVehicleStatus.INSTALLED, CampaignVehicleStatus.ACTIVE,
			CampaignVehicleStatus.INCIDENT, CampaignVehicleStatus.REMOVED, CampaignVehicleStatus.COMPLETED);

	private final CampaignRepository campaigns;

	private final CampaignVehicleRepository vehicles;

	private final CampaignService campaignService;

	private final OrganizationRepository organizations;

	private final ServicePlanRepository plans;

	private final FileStorageService fileStorage;

	private final FileAccessService fileAccess;

	private final FileConfirmationService fileConfirmation;

	private final NotificationService notifications;

	private final DomainEventService events;

	private final TransactionTemplate transactions;

	public CampaignDashboardDto dashboard(AuthenticatedUser principal, UUID campaignId) {
		CampaignDto campaign = campaignService.detail(principal, campaignId);
		boolean kmTracking = kmTracking(principal);
		List<ZoneSlotsRowDto> zones = vehicles.findZoneSlots(campaignId);
		SlotsDto slots = totals(campaign.vehiclesRequired(), zones);
		List<KmByPlateRowDto> kmByPlate = vehicles.findKmByPlate(campaignId);
		List<KmByDayRowDto> kmByDay = List.of();
		String notice = KM_NOTICE;
		if (kmTracking) {
			kmByDay = vehicles.findKmByDay(campaignId);
			notice = null;
		}
		if (!kmTracking) {
			kmByPlate.forEach(row -> row.setKm(BigDecimal.ZERO));
		}
		BigDecimal kmTotal = kmByPlate.stream().map(KmByPlateRowDto::getKm).reduce(BigDecimal.ZERO, BigDecimal::add);
		long daysTotal = ChronoUnit.DAYS.between(campaign.startsOn(), campaign.endsOn()) + 1;
		long elapsed = Math.clamp(ChronoUnit.DAYS.between(campaign.startsOn(), today()), 0, daysTotal);
		long daysRemaining = daysTotal - elapsed;
		if (FINISHED.contains(campaign.status())) {
			daysRemaining = 0;
		}
		ConfirmationSummaryDto confirmation = new ConfirmationSummaryDto(vehicles.findUnconfirmedPlates(campaignId),
				Math.max(0, slots.contracted() - slots.reserved()));
		List<DamageDto> damages = vehicles.findDamages(campaignId).stream()
				.map(row -> new DamageDto(row.getId(), row.getPlate(), row.getNote(), link(row.getPhotoFileId()).url(), row.getAt(), row.getRecordedBy()))
				.toList();
		return new CampaignDashboardDto(campaign, kmTracking, notice, slots, zones, vehicles.findParticipation(campaignId), confirmation, kmTotal, kmByDay,
				kmByPlate, daysTotal, daysRemaining, damages, vehicles.findIncidents(campaignId), vehicles.findEvents(campaignId, EVENTS_SHOWN),
				vehicles.findReceipts(campaignId));
	}

	public List<CampaignVehicleRowDto> vehicles(AuthenticatedUser principal, UUID campaignId, Set<CampaignVehicleStatus> statuses, String plate) {
		owned(principal, campaignId);
		List<CampaignVehicleRowDto> rows = vehicles.findRows(campaignId, statuses, normalizedPlate(plate));
		hideKilometers(principal, rows);
		return rows;
	}

	public List<PhotoDto> photos(AuthenticatedUser principal, UUID campaignId, String plate) {
		owned(principal, campaignId);
		return vehicles.findPhotos(campaignId, normalizedPlate(plate)).stream()
				.map(row -> {
					DownloadUrlDto link = link(row.getFileId());
					return new PhotoDto(row.getId(), row.getCampaignVehicleId(), row.getKind(), row.getAngle(), link.url(), link.expiresAt(), row.getSha256(),
							row.getCapturedAt(), row.getReceivedAt(), row.isFlagged());
				})
				.toList();
	}

	public List<VehiclePositionRowDto> positions(AuthenticatedUser principal, UUID campaignId) {
		owned(principal, campaignId);
		DomainGuard.require(kmTracking(principal), KM_NOTICE);
		return vehicles.findDelayedPositions(campaignId, Instant.now().minus(POSITION_DELAY));
	}

	public CampaignDto cancel(AuthenticatedUser principal, UUID campaignId, String reason) {
		String motive = reason.strip();
		transactions.executeWithoutResult(status -> {
			Campaign campaign = owned(principal, campaignId);
			DomainGuard.require(campaign.getStatus() != CampaignStatus.CANCELLED, "A campanha já está cancelada.");
			DomainGuard.require(CANCELLABLE.contains(campaign.getStatus()), "Só é possível cancelar a campanha antes de ficar ativa.");
			DomainGuard.require(!vehicles.existsByCampaignIdAndStatusIn(campaignId, ON_THE_ROAD),
					"Já há carros com o vinil aplicado: fale com a Via Media para cancelar esta campanha.");
			List<CampaignVehicle> reserved = vehicles.findByCampaignIdAndStatusIn(campaignId, RESERVATIONS);
			reserved.forEach(CampaignVehicle::release);
			vehicles.saveAllAndFlush(reserved);
			campaign.cancel(motive);
			campaigns.saveAndFlush(campaign);
			events.record(campaignId, "CAMPAIGN_CANCELLED", "Campanha cancelada: " + motive);
			String body = "A campanha «" + campaign.getTitle() + "» foi cancelada pela empresa de publicidade. As reservas dos seus carros foram "
					+ "libertadas e eles ficam livres para outras campanhas.";
			vehicles.findParticipantRecipients(campaignId, null)
					.forEach(recipient -> notifications.notify(recipient.getUserId(), NotificationTopic.CONFIRMATIONS, "Campanha cancelada", body,
							recipient.getArea() + "/campaigns/" + campaignId));
		});
		return campaignService.detail(principal, campaignId);
	}

	public CampaignVehicleRowDto releaseUnconfirmed(AuthenticatedUser principal, UUID campaignId, UUID campaignVehicleId) {
		transactions.executeWithoutResult(status -> {
			Campaign campaign = owned(principal, campaignId);
			CampaignVehicle vehicle = vehicles.findByIdAndCampaignId(campaignVehicleId, campaignId)
					.orElseThrow(() -> new ResourceNotFoundException("Carro não encontrado nesta campanha."));
			DomainGuard.require(vehicle.getStatus() == CampaignVehicleStatus.AWAITING_CONFIRMATION,
					"Só é possível retirar carros que estão à espera de confirmação.");
			vehicle.answerConfirmation(ConfirmationAnswer.NO_RESPONSE);
			vehicles.saveAndFlush(vehicle);
			if (campaign.getVehiclesConfirmed() > 0) {
				campaign.releaseVehicle();
				campaigns.saveAndFlush(campaign);
			}
			String plate = vehicle.getVehicle().plate().value();
			events.record(campaignId, "VEHICLE_RELEASED", "Carro " + plate + " retirado por falta de resposta à confirmação; a vaga foi reaberta.");
			String body = "O carro " + plate + " foi retirado da campanha «" + campaign.getTitle() + "» por falta de resposta à confirmação.";
			vehicles.findParticipantRecipients(campaignId, vehicle.getOrganizationId())
					.forEach(recipient -> notifications.notify(recipient.getUserId(), NotificationTopic.CONFIRMATIONS, "Carro retirado da campanha", body,
							recipient.getArea() + "/campaigns/" + campaignId));
		});
		CampaignVehicleRowDto row = vehicles.findRow(campaignId, campaignVehicleId).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		hideKilometers(principal, List.of(row));
		return row;
	}

	public List<StoredFileDto> receiptsArchive(AuthenticatedUser principal, UUID campaignId) {
		owned(principal, campaignId);
		List<ReceiptRowDto> receipts = vehicles.findReceipts(campaignId);
		DomainGuard.require(!receipts.isEmpty(), "Ainda não há recibos nesta campanha.");
		return receipts.stream()
				.map(receipt -> {
					StoredFileDto file = fileConfirmation.ready(receipt.getFileId());
					file.setOriginalName(receipt.getFileName());
					return file;
				})
				.toList();
	}

	private void hideKilometers(AuthenticatedUser principal, List<CampaignVehicleRowDto> rows) {
		if (kmTracking(principal)) {
			return;
		}
		rows.forEach(row -> row.setKmTotal(BigDecimal.ZERO));
	}

	private boolean kmTracking(AuthenticatedUser principal) {
		return organizations.findById(principal.organizationId())
				.map(Organization::getPlanId)
				.flatMap(plans::findById)
				.filter(plan -> plan.includes(PlanFeature.KM_TRACKING))
				.isPresent();
	}

	private DownloadUrlDto link(UUID fileId) {
		return fileAccess.downloadUrl(fileStorage.details(fileId));
	}

	private Campaign owned(AuthenticatedUser principal, UUID campaignId) {
		return campaigns.findById(campaignId)
				.filter(campaign -> campaign.getAgencyOrgId().equals(principal.organizationId()))
				.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
	}

	private static SlotsDto totals(int contracted, List<ZoneSlotsRowDto> zones) {
		return new SlotsDto(contracted, zones.stream().mapToInt(ZoneSlotsRowDto::getReserved).sum(), zones.stream().mapToInt(ZoneSlotsRowDto::getConfirmed).sum(),
				zones.stream().mapToInt(ZoneSlotsRowDto::getInstalled).sum(), zones.stream().mapToInt(ZoneSlotsRowDto::getActive).sum(),
				zones.stream().mapToInt(ZoneSlotsRowDto::getPending).sum(), zones.stream().mapToInt(ZoneSlotsRowDto::getNoShows).sum(),
				zones.stream().mapToInt(ZoneSlotsRowDto::getReleased).sum());
	}

	private static String normalizedPlate(String plate) {
		return Optional.ofNullable(plate).map(String::strip).filter(text -> !text.isEmpty()).map(String::toUpperCase).orElse(null);
	}

	private static LocalDate today() {
		return LocalDate.now(LISBON);
	}

}

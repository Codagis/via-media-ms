package com.br.backend.viamedia.campaign.service;

import com.br.backend.viamedia.campaign.dto.CampaignReportDto;
import com.br.backend.viamedia.campaign.dto.KmByMunicipalityRowDto;
import com.br.backend.viamedia.campaign.dto.PhotoRowDto;
import com.br.backend.viamedia.campaign.dto.ReportCampaignDto;
import com.br.backend.viamedia.campaign.dto.ReportPhotoDto;
import com.br.backend.viamedia.campaign.dto.ReportSlotsDto;
import com.br.backend.viamedia.campaign.dto.ReportVehicleDto;
import com.br.backend.viamedia.campaign.dto.ReportVehicleRowDto;
import com.br.backend.viamedia.campaign.dto.ReportWhiteLabelDto;
import com.br.backend.viamedia.campaign.dto.ZoneSlotsRowDto;
import com.br.backend.viamedia.campaign.entity.Campaign;
import com.br.backend.viamedia.campaign.enums.CampaignVehicleStatus;
import com.br.backend.viamedia.campaign.repository.CampaignRepository;
import com.br.backend.viamedia.campaign.repository.CampaignVehicleRepository;
import com.br.backend.viamedia.campaign.vo.AdvertiserIdentity;
import com.br.backend.viamedia.campaign.vo.CampaignMilestones;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.HexColor;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import com.br.backend.viamedia.organization.vo.WhiteLabel;
import com.br.backend.viamedia.plan.enums.PlanFeature;
import com.br.backend.viamedia.plan.repository.ServicePlanRepository;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.dto.DownloadUrlDto;
import com.br.backend.viamedia.storage.service.FileAccessService;
import com.br.backend.viamedia.storage.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Relatório final da campanha (T-02.04) para a empresa de publicidade dona dela e para a marca anunciante. Só existe
 * quando a campanha teve carros instalados e todos os carros estão num estado final. A versão da marca não leva
 * valores, e nenhuma das versões identifica frotas ou motoristas. Os quilómetros e os concelhos só aparecem com a
 * função Quilómetros no plano da empresa de publicidade. A campanha de outra conta responde como inexistente.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Service
@RequiredArgsConstructor
public class CampaignReportService {

	private static final String NOT_FOUND = "Campanha não encontrada.";

	private static final String NOT_READY = "O relatório final só fica disponível quando todos os carros da campanha estiverem concluídos.";

	private static final String KM_NOTICE = "Os quilómetros e os concelhos não estão incluídos no plano da empresa de publicidade.";

	private static final Set<UserRole> AGENCY_ROLES = Set.of(UserRole.AGENCY_ADMIN, UserRole.AGENCY_USER);

	private static final Set<CampaignVehicleStatus> NOT_FINISHED = Set.of(CampaignVehicleStatus.RESERVED, CampaignVehicleStatus.AWAITING_CONFIRMATION,
			CampaignVehicleStatus.CONFIRMED, CampaignVehicleStatus.FINAL_CONFIRMED, CampaignVehicleStatus.INSTALLED, CampaignVehicleStatus.ACTIVE,
			CampaignVehicleStatus.INCIDENT, CampaignVehicleStatus.REMOVED);

	private final CampaignRepository campaigns;

	private final CampaignVehicleRepository vehicles;

	private final OrganizationRepository organizations;

	private final ServicePlanRepository plans;

	private final FileStorageService fileStorage;

	private final FileAccessService fileAccess;

	private final TransactionTemplate transactions;

	public CampaignReportDto report(AuthenticatedUser principal, UUID campaignId) {
		return transactions.execute(status -> build(principal, campaignId));
	}

	private CampaignReportDto build(AuthenticatedUser principal, UUID campaignId) {
		Campaign campaign = campaigns.findById(campaignId).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		boolean agencyView = isAgencyOf(principal, campaign);
		if (!agencyView && !isBrandOf(principal, campaign)) {
			throw new ResourceNotFoundException(NOT_FOUND);
		}
		List<ReportVehicleRowDto> installed = vehicles.findReportVehicles(campaignId);
		DomainGuard.require(!installed.isEmpty() && !vehicles.existsByCampaignIdAndStatusIn(campaignId, NOT_FINISHED), NOT_READY);
		Organization agency = organizations.findById(campaign.getAgencyOrgId()).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		boolean kmTracking = kmTracking(agency);
		List<KmByMunicipalityRowDto> municipalities = List.of();
		String notice = KM_NOTICE;
		if (kmTracking) {
			municipalities = vehicles.findKmByMunicipality(campaignId);
			notice = null;
		}
		if (!kmTracking) {
			installed.forEach(row -> row.setKm(BigDecimal.ZERO));
		}
		Map<UUID, List<ReportPhotoDto>> photos = vehicles.findInstallationPhotos(campaignId).stream()
				.collect(Collectors.groupingBy(PhotoRowDto::getCampaignVehicleId, Collectors.mapping(this::photo, Collectors.toList())));
		List<ReportVehicleDto> rows = installed.stream()
				.map(row -> new ReportVehicleDto(row.getCampaignVehicleId(), row.getPlate(), row.getCategory(), row.getZone(), row.getStatus(),
						row.getInstalledAt(), row.getRemovedAt(), row.getKm(), photos.getOrDefault(row.getCampaignVehicleId(), List.of())))
				.toList();
		BigDecimal kmTotal = installed.stream().map(ReportVehicleRowDto::getKm).reduce(BigDecimal.ZERO, BigDecimal::add);
		List<String> noShows = vehicles.findPlatesInStatus(campaignId, CampaignVehicleStatus.NO_SHOW);
		int completed = (int) installed.stream().filter(row -> row.getStatus() == CampaignVehicleStatus.COMPLETED).count();
		ReportSlotsDto slots = new ReportSlotsDto(campaign.getVehiclesRequired(), installed.size(), completed, noShows.size());
		long days = ChronoUnit.DAYS.between(campaign.getPeriod().startsOn(), campaign.getPeriod().endsOn()) + 1;
		return new CampaignReportDto(summary(campaign, agency, agencyView), whiteLabel(agency), kmTracking, notice, slots, days, kmTotal, rows, municipalities,
				noShows, vehicles.findIncidents(campaignId), Instant.now());
	}

	private ReportCampaignDto summary(Campaign campaign, Organization agency, boolean agencyView) {
		BigDecimal monthlyAmount = Optional.of(agencyView).filter(Boolean::booleanValue).map(own -> campaign.getPayment().monthlyAmount().amount()).orElse(null);
		Instant completedAt = Optional.ofNullable(campaign.getMilestones()).map(CampaignMilestones::completedAt).orElse(null);
		List<String> zones = vehicles.findZoneSlots(campaign.getId()).stream().map(ZoneSlotsRowDto::getLabel).toList();
		return new ReportCampaignDto(campaign.getId(), campaign.getTitle(), campaign.getAdvertiser().name(), agency.getName(), campaign.getStatus(),
				campaign.getPeriod().startsOn(), campaign.getPeriod().endsOn(), completedAt, campaign.categories().stream().sorted().toList(),
				campaign.applicationTypes().stream().sorted().toList(), zones, monthlyAmount);
	}

	private ReportWhiteLabelDto whiteLabel(Organization agency) {
		Optional<WhiteLabel> brand = Optional.ofNullable(agency.getWhiteLabel());
		String logoUrl = brand.map(WhiteLabel::logo).map(FileReference::fileId).map(fileId -> link(fileId).url()).orElse(null);
		String primary = brand.map(WhiteLabel::primaryColor).map(HexColor::value).orElse(null);
		String secondary = brand.map(WhiteLabel::secondaryColor).map(HexColor::value).orElse(null);
		return new ReportWhiteLabelDto(logoUrl, primary, secondary);
	}

	private ReportPhotoDto photo(PhotoRowDto row) {
		DownloadUrlDto link = link(row.getFileId());
		return new ReportPhotoDto(row.getId(), row.getAngle(), link.url(), link.expiresAt(), row.getCapturedAt());
	}

	private DownloadUrlDto link(UUID fileId) {
		return fileAccess.downloadUrl(fileStorage.details(fileId));
	}

	private boolean kmTracking(Organization agency) {
		return Optional.ofNullable(agency.getPlanId())
				.flatMap(plans::findById)
				.filter(plan -> plan.includes(PlanFeature.KM_TRACKING))
				.isPresent();
	}

	private static boolean isAgencyOf(AuthenticatedUser principal, Campaign campaign) {
		return principal.roles().stream().anyMatch(AGENCY_ROLES::contains) && campaign.getAgencyOrgId().equals(principal.organizationId());
	}

	private static boolean isBrandOf(AuthenticatedUser principal, Campaign campaign) {
		return principal.roles().contains(UserRole.ADVERTISER_USER)
				&& Optional.ofNullable(campaign.getAdvertiser()).map(AdvertiserIdentity::organizationId).filter(principal.organizationId()::equals).isPresent();
	}

}

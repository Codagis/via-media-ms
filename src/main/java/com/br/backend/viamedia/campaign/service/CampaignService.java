package com.br.backend.viamedia.campaign.service;

import com.br.backend.viamedia.campaign.dto.CampaignDto;
import com.br.backend.viamedia.campaign.dto.CampaignListFilter;
import com.br.backend.viamedia.campaign.dto.CampaignRequest;
import com.br.backend.viamedia.campaign.dto.CampaignSummaryDto;
import com.br.backend.viamedia.campaign.dto.CampaignZoneDto;
import com.br.backend.viamedia.campaign.dto.CampaignZoneRequest;
import com.br.backend.viamedia.campaign.dto.ContractRowDto;
import com.br.backend.viamedia.campaign.dto.ContractSnapshotDto;
import com.br.backend.viamedia.campaign.dto.PaymentPlanDto;
import com.br.backend.viamedia.campaign.dto.PaymentPlanRequest;
import com.br.backend.viamedia.campaign.dto.PricingQuoteDto;
import com.br.backend.viamedia.campaign.dto.ScheduledPlaceDto;
import com.br.backend.viamedia.campaign.dto.ScheduledPlaceRequest;
import com.br.backend.viamedia.campaign.entity.Campaign;
import com.br.backend.viamedia.campaign.entity.CampaignContract;
import com.br.backend.viamedia.campaign.entity.CampaignZone;
import com.br.backend.viamedia.campaign.enums.ApplicationType;
import com.br.backend.viamedia.campaign.enums.CampaignAudience;
import com.br.backend.viamedia.campaign.enums.CampaignStatus;
import com.br.backend.viamedia.campaign.enums.PaymentPlanKind;
import com.br.backend.viamedia.campaign.enums.PaymentResponsibility;
import com.br.backend.viamedia.campaign.enums.ZoneScope;
import com.br.backend.viamedia.campaign.repository.CampaignContractRepository;
import com.br.backend.viamedia.campaign.repository.CampaignRepository;
import com.br.backend.viamedia.campaign.vo.AdvertiserIdentity;
import com.br.backend.viamedia.campaign.vo.ParticipantPayment;
import com.br.backend.viamedia.campaign.vo.PlanSnapshot;
import com.br.backend.viamedia.campaign.vo.PricingInput;
import com.br.backend.viamedia.campaign.vo.RemovalPlan;
import com.br.backend.viamedia.campaign.vo.VinylApplication;
import com.br.backend.viamedia.commons.dto.PageResponse;
import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.DateRange;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.commons.vo.ScheduledPlace;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import com.br.backend.viamedia.locality.dto.LocationDto;
import com.br.backend.viamedia.locality.service.LocalityQueryService;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.DamagePolicy;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.ServicePackage;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import com.br.backend.viamedia.organization.vo.InstallDefaults;
import com.br.backend.viamedia.payment.service.AgencyReceivableService;
import com.br.backend.viamedia.plan.entity.ServicePlan;
import com.br.backend.viamedia.plan.enums.PlanFeature;
import com.br.backend.viamedia.plan.repository.ServicePlanRepository;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.service.FileConfirmationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Formulário da campanha (T-02.02): a empresa de publicidade cria e edita o rascunho, com a sugestão de preço guardada,
 * e publica-o. Ao publicar, o plano em vigor fica congelado na campanha, os termos ficam num snapshot imutável com o
 * hash SHA-256 do JSON canónico (chaves por ordem alfabética, sem espaços) e a campanha abre as inscrições. Cada conta
 * só vê e altera as próprias campanhas: as de outra conta respondem como inexistentes. Depois de publicada, a campanha
 * não muda: a empresa cancela-a e cria outra.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Service
@RequiredArgsConstructor
public class CampaignService {

	private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

	private static final String NOT_FOUND = "Campanha não encontrada.";

	private static final int FIRST_CONTRACT_VERSION = 1;

	private static final String VAT_NOTE = "Valores sem IVA: acresce IVA à taxa legal, exceto para quem está isento.";

	private static final TypeReference<Map<String, Object>> TERMS_TYPE = new TypeReference<>() {
	};

	private final CampaignRepository campaigns;

	private final CampaignContractRepository contracts;

	private final OrganizationRepository organizations;

	private final ServicePlanRepository plans;

	private final LocalityQueryService localities;

	private final PricingService pricing;

	private final FileConfirmationService files;

	private final AgencyReceivableService receivables;

	private final TransactionTemplate transactions;

	private final JsonMapper json;

	public PageResponse<CampaignSummaryDto> list(AuthenticatedUser principal, CampaignListFilter filter, Pageable pageable) {
		boolean periodInverted = Optional.ofNullable(filter.from())
				.flatMap(from -> Optional.ofNullable(filter.to()).map(to -> to.isBefore(from)))
				.orElse(false);
		if (periodInverted) {
			throw new InvalidFieldsException(Map.of("to", "O fim do período tem de ser depois do início."));
		}
		return PageResponse.of(campaigns.findByAgency(principal.organizationId(), filter, pageable));
	}

	public CampaignDto detail(AuthenticatedUser principal, UUID campaignId) {
		return transactions.execute(status -> toDto(owned(principal, campaignId)));
	}

	public CampaignDto create(AuthenticatedUser principal, CampaignRequest request) {
		Organization agency = agency(principal.organizationId());
		Draft draft = validate(agency, request);
		FileReference logo = logo(principal, request.logoFileId(), null).or(draft::advertiserLogo).orElse(null);
		UUID campaignId = transactions.execute(status -> {
			Campaign campaign = new Campaign(agency.getId(), draft.advertiser(), request.title().strip(), draft.period(), draft.vehicles(), draft.payment(),
					draft.vinyl(), draft.installation());
			fill(campaign, request, draft, logo);
			return campaigns.saveAndFlush(campaign).getId();
		});
		return detail(principal, campaignId);
	}

	public CampaignDto update(AuthenticatedUser principal, UUID campaignId, CampaignRequest request) {
		Organization agency = agency(principal.organizationId());
		Campaign current = transactions.execute(status -> owned(principal, campaignId));
		requireEditable(current, request.version());
		Draft draft = validate(agency, request);
		FileReference logo = logo(principal, request.logoFileId(), current.getLogo()).or(draft::advertiserLogo).orElse(null);
		transactions.executeWithoutResult(status -> {
			Campaign campaign = owned(principal, campaignId);
			requireEditable(campaign, request.version());
			campaign.revise(draft.advertiser(), request.title().strip(), draft.period(), draft.vehicles(), draft.payment(), draft.vinyl(), draft.installation());
			campaign.clearZones();
			campaigns.saveAndFlush(campaign);
			fill(campaign, request, draft, logo);
			campaigns.saveAndFlush(campaign);
		});
		return detail(principal, campaignId);
	}

	public CampaignDto publish(AuthenticatedUser principal, UUID campaignId) {
		transactions.executeWithoutResult(status -> {
			Campaign campaign = owned(principal, campaignId);
			Organization agency = agency(principal.organizationId());
			DomainGuard.require(campaign.getStatus() == CampaignStatus.DRAFT, "A campanha já foi publicada.");
			DomainGuard.require(agency.isApproved(), "Só contas validadas pela Via Media podem publicar campanhas.");
			ServicePlan plan = plan(agency).orElseThrow(() -> new DomainRuleViolationException("Escolha um plano antes de publicar a campanha."));
			DomainGuard.require(!campaign.getPeriod().startsOn().isBefore(today()), "A data de início já passou: altere as datas antes de publicar.");
			DomainGuard.require(categoriesAllowed(Optional.of(plan), campaign.categories()),
					"O seu plano só inclui a categoria Standard: altere as categorias antes de publicar.");
			PricingQuoteDto quote = pricing.calculate(pricingInput(campaign), Optional.of(plan.getPricePerVehicle().amount()));
			campaign.publish(new PlanSnapshot(plan.getName(), plan.getPricePerVehicle()), json.writeValueAsString(quote), plan.includes(PlanFeature.NO_SHOW));
			campaign.openEnrollment();
			campaigns.saveAndFlush(campaign);
			String terms = json.writeValueAsString(terms(campaign, agency));
			contracts.saveAndFlush(new CampaignContract(campaign.getId(), FIRST_CONTRACT_VERSION, terms, Sha256Digest.digestOf(terms)));
			Optional.ofNullable(campaign.getAdvertiser().organizationId())
					.filter(advertiserId -> !agency.isDirectBrand())
					.ifPresent(advertiserId -> receivables.openBrandPayment(campaign.getId(), agency.getId(), advertiserId, agency.getIban(),
							campaign.getInstallation().date()));
		});
		return detail(principal, campaignId);
	}

	private Draft validate(Organization agency, CampaignRequest request) {
		Map<String, String> problems = new LinkedHashMap<>();
		LocalDate today = today();
		Optional<ServicePlan> plan = plan(agency);
		Optional<Advertiser> advertiser = advertiser(agency, request.advertiserOrgId());
		Optional<InstallDefaults> defaults = Optional.ofNullable(agency.getInstallDefaults());
		Optional<ScheduledPlaceRequest> removal = Optional.ofNullable(request.removal());
		boolean removalByInstaller = Optional.ofNullable(request.removalByInstaller())
				.orElseGet(() -> removal.isPresent() && defaults.map(InstallDefaults::installerRemoves).orElse(false));
		List<String> interiorItems = Optional.ofNullable(request.interiorItems()).orElse(List.of());
		report(problems, "advertiserOrgId", advertiser.isEmpty(), "Escolha a marca entre os seus clientes.");
		report(problems, "startsOn", request.startsOn().isBefore(today), "A campanha não pode começar no passado.");
		report(problems, "endsOn", !request.endsOn().isAfter(request.startsOn()), "O fim tem de ser depois do início.");
		report(problems, "installation", request.installation().date().isAfter(request.startsOn()), "A instalação tem de ser até ao início da campanha.");
		report(problems, "installation", request.installation().date().isBefore(today), "A instalação não pode ser no passado.");
		report(problems, "removal", removal.filter(place -> place.date().isBefore(request.endsOn())).isPresent(),
				"A remoção tem de ser no fim da campanha ou depois.");
		report(problems, "removal", removalByInstaller && removal.isEmpty(), "A remoção pelo instalador precisa de data, hora e morada.");
		paymentPlanProblem(request.paymentPlan()).ifPresent(message -> report(problems, "paymentPlan", true, message));
		report(problems, "categories", !categoriesAllowed(plan, request.categories()),
				"O seu plano só inclui a categoria Standard. Mude de plano para escolher outras.");
		report(problems, "applicationTypes", request.applicationTypes().contains(ApplicationType.FULL_WRAP),
				"O revestimento integral só existe em campanhas antigas.");
		report(problems, "interiorItems", request.applicationTypes().contains(ApplicationType.INTERIOR) && interiorItems.isEmpty(),
				"Indique o que vai no interior do veículo.");
		zoneProblem(request.zones()).ifPresent(message -> report(problems, "zones", true, message));
		if (!problems.isEmpty()) {
			throw new InvalidFieldsException(problems);
		}
		DateRange period = DateRange.of(request.startsOn(), request.endsOn());
		int vehicles = request.zones().stream().mapToInt(CampaignZoneRequest::vehicles).sum();
		Money monthly = Money.euros(request.monthlyAmount());
		ParticipantPayment payment = payment(request.paymentPlan(), monthly, monthly.times(pricing.months(period)), paidBy(agency));
		DamagePolicy damagePolicy = Optional.ofNullable(request.damagePolicy())
				.or(() -> defaults.map(InstallDefaults::damagePolicy))
				.orElse(DamagePolicy.DO_NOT_APPLY);
		VinylApplication vinyl = new VinylApplication(request.vinylSize(), interiorItems.stream().map(String::strip).toArray(String[]::new), request.minDailyKm(),
				Optional.ofNullable(request.installRules()).orElse(List.of()).stream().map(String::strip).toArray(String[]::new), damagePolicy);
		String removalConditions = Optional.ofNullable(blankToNull(request.removalConditions())).or(() -> defaults.map(InstallDefaults::removalConditions)).orElse(null);
		Short claimDays = Optional.ofNullable(request.claimDays()).map(Integer::shortValue).or(() -> defaults.map(InstallDefaults::claimDays)).orElse(null);
		RemovalPlan removalPlan = new RemovalPlan(removal.map(CampaignService::place).orElse(null), removalByInstaller, removalConditions, claimDays);
		PricingInput input = new PricingInput(request.monthlyAmount(), request.categories(), districts(request.zones()), period, request.applicationTypes(),
				request.vinylSize(), vehicles);
		String quote = json.writeValueAsString(pricing.calculate(input, plan.map(found -> found.getPricePerVehicle().amount())));
		Advertiser chosen = advertiser.orElseThrow();
		return new Draft(chosen.identity(), chosen.logo(), period, vehicles, payment, vinyl, place(request.installation()), removalPlan, quote);
	}

	private void fill(Campaign campaign, CampaignRequest request, Draft draft, FileReference logo) {
		campaign.describe(blankToNull(request.conditions()), logo, null);
		campaign.target(request.categories(), request.applicationTypes(), Optional.ofNullable(request.audience()).orElse(CampaignAudience.ALL));
		campaign.planRemoval(draft.removal());
		request.zones().forEach(zone -> campaign.addZone(zone.scope(), blankToNull(zone.district()), blankToNull(zone.municipality()), zone.vehicles(),
				Optional.ofNullable(zone.excluded()).orElse(List.of()).stream().map(String::strip).toList()));
		campaign.price(draft.quote());
	}

	private void requireEditable(Campaign campaign, Long version) {
		DomainGuard.require(campaign.getStatus() == CampaignStatus.DRAFT,
				"Depois de publicada, a campanha não pode ser alterada: cancele-a e crie outra.");
		if (version == null) {
			throw new InvalidFieldsException(Map.of("version", "Indique a versão da campanha que está a editar."));
		}
		if (version != campaign.getVersion()) {
			throw new ResourceConflictException("A campanha foi alterada por outra pessoa. Recarregue para ver a versão atual.");
		}
	}

	private Optional<String> zoneProblem(List<CampaignZoneRequest> zones) {
		Map<String, List<String>> municipalities = localities.locations().stream()
				.collect(Collectors.toMap(LocationDto::district, LocationDto::municipalities));
		Set<String> keys = new HashSet<>();
		boolean repeated = zones.stream()
				.map(zone -> zone.scope() + "|" + blankToNull(zone.district()) + "|" + blankToNull(zone.municipality()))
				.anyMatch(key -> !keys.add(key));
		if (repeated) {
			return Optional.of("Há zonas repetidas: junte os carros na mesma zona.");
		}
		return zones.stream().map(zone -> zoneProblem(zone, municipalities)).flatMap(Optional::stream).findFirst();
	}

	private static Optional<String> zoneProblem(CampaignZoneRequest zone, Map<String, List<String>> municipalities) {
		String district = blankToNull(zone.district());
		String municipality = blankToNull(zone.municipality());
		List<String> excluded = Optional.ofNullable(zone.excluded()).orElse(List.of());
		if (!zone.scope().accepts(district, municipality)) {
			return Optional.of("Cada zona precisa do distrito e do concelho certos para o âmbito escolhido.");
		}
		List<String> known = Optional.ofNullable(district).map(municipalities::get).orElse(List.of());
		boolean unknownPlace = district != null && !municipalities.containsKey(district) || municipality != null && !known.contains(municipality);
		if (unknownPlace) {
			return Optional.of("Escolha o distrito e o concelho da lista.");
		}
		if (!excluded.isEmpty() && zone.scope() != ZoneScope.DISTRICT) {
			return Optional.of("Só um distrito inteiro pode ter concelhos excluídos.");
		}
		if (!known.containsAll(excluded.stream().map(String::strip).toList())) {
			return Optional.of("Os concelhos excluídos têm de ser do distrito da zona.");
		}
		return Optional.empty();
	}

	private static Optional<String> paymentPlanProblem(PaymentPlanRequest plan) {
		if (plan.kind() == PaymentPlanKind.SINGLE && plan.date() == null) {
			return Optional.of("Indique a data do pagamento.");
		}
		boolean invalidDay = plan.day() == null || plan.day() < 1 || plan.day() > 31;
		if (plan.kind() == PaymentPlanKind.MONTHLY && invalidDay) {
			return Optional.of("Escolha um dia entre 1 e 31.");
		}
		return Optional.empty();
	}

	private static ParticipantPayment payment(PaymentPlanRequest plan, Money monthly, Money total, PaymentResponsibility paidBy) {
		if (plan.kind() == PaymentPlanKind.MONTHLY) {
			return ParticipantPayment.monthly(monthly, total, plan.day().shortValue(), paidBy);
		}
		return ParticipantPayment.single(monthly, total, plan.date(), paidBy);
	}

	private static PaymentResponsibility paidBy(Organization agency) {
		if (agency.getServicePackage() == ServicePackage.PLATFORM_ONLY) {
			return PaymentResponsibility.AGENCY;
		}
		return PaymentResponsibility.VIA_MEDIA;
	}

	private static boolean categoriesAllowed(Optional<ServicePlan> plan, Set<VehicleCategory> categories) {
		return plan.filter(found -> found.includes(PlanFeature.CATEGORIES)).isPresent() || categories.stream().allMatch(VehicleCategory.STANDARD::equals);
	}

	private Optional<Advertiser> advertiser(Organization agency, UUID advertiserOrgId) {
		if (agency.isDirectBrand()) {
			return Optional.of(new Advertiser(new AdvertiserIdentity(null, agency.getName()), Optional.ofNullable(agency.getLogo())));
		}
		return Optional.ofNullable(advertiserOrgId)
				.flatMap(organizations::findById)
				.filter(client -> client.getType() == OrganizationType.ADVERTISER && agency.getId().equals(client.getAgencyOrgId()))
				.map(client -> new Advertiser(new AdvertiserIdentity(client.getId(), client.getName()), Optional.ofNullable(client.getLogo())));
	}

	private Optional<FileReference> logo(AuthenticatedUser principal, UUID fileId, FileReference current) {
		if (fileId == null) {
			return Optional.empty();
		}
		if (current != null && fileId.equals(current.fileId())) {
			return Optional.of(current);
		}
		return Optional.of(files.readyReference(fileId, principal.id()));
	}

	private Optional<ServicePlan> plan(Organization agency) {
		return Optional.ofNullable(agency.getPlanId()).flatMap(plans::findById);
	}

	private Organization agency(UUID organizationId) {
		return organizations.findById(organizationId)
				.filter(organization -> organization.getType() == OrganizationType.AGENCY)
				.orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
	}

	private Campaign owned(AuthenticatedUser principal, UUID campaignId) {
		return campaigns.findById(campaignId)
				.filter(campaign -> campaign.getAgencyOrgId().equals(principal.organizationId()))
				.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
	}

	private PricingInput pricingInput(Campaign campaign) {
		List<String> districts = campaign.zones().stream().map(CampaignZone::getDistrict).filter(Objects::nonNull).distinct().toList();
		return new PricingInput(campaign.getPayment().monthlyAmount().amount(), campaign.categories(), districts, campaign.getPeriod(),
				campaign.applicationTypes(), campaign.getVinyl().size(), campaign.getVehiclesRequired());
	}

	private Map<String, Object> terms(Campaign campaign, Organization agency) {
		Map<String, Object> terms = new TreeMap<>();
		terms.put("agency", agency.getName());
		terms.put("advertiser", campaign.getAdvertiser().name());
		terms.put("title", campaign.getTitle());
		terms.put("audience", campaign.getAudience().name());
		terms.put("monthlyAmount", campaign.getPayment().monthlyAmount().amount());
		terms.put("amountPerVehicle", campaign.getPayment().amountPerVehicle().amount());
		terms.put("vat", VAT_NOTE);
		terms.put("paymentPlan", paymentPlanTerms(campaign.getPayment()));
		terms.put("paymentBy", campaign.getPayment().paidBy().name());
		terms.put("startsOn", campaign.getPeriod().startsOn().toString());
		terms.put("endsOn", campaign.getPeriod().endsOn().toString());
		terms.put("vehiclesRequired", campaign.getVehiclesRequired());
		terms.put("categories", campaign.categories().stream().sorted().map(Enum::name).toList());
		terms.put("zones", campaign.zones().stream().map(CampaignService::zoneTerms)
				.sorted(Comparator.comparing(zone -> String.valueOf(zone.values()))).toList());
		terms.put("applicationTypes", campaign.applicationTypes().stream().sorted().map(Enum::name).toList());
		terms.put("interiorItems", campaign.getVinyl().interiorItemList());
		terms.put("vinylSize", campaign.getVinyl().size().name());
		terms.put("minDailyKm", campaign.getVinyl().minDailyKm());
		terms.put("installation", placeTerms(campaign.getInstallation()));
		terms.put("removal", Optional.ofNullable(campaign.getRemoval().schedule()).map(CampaignService::placeTerms).orElse(null));
		terms.put("removalByInstaller", campaign.getRemoval().byInstaller());
		terms.put("removalConditions", campaign.getRemoval().conditions());
		terms.put("claimDays", campaign.getRemoval().claimDays());
		terms.put("damagePolicy", campaign.getVinyl().damagePolicy().name());
		terms.put("installRules", campaign.getVinyl().installRuleList());
		terms.put("conditions", campaign.getConditions());
		terms.put("planName", campaign.getPlan().planName());
		terms.put("planFeePerVehicle", campaign.getPlan().feePerVehicle().amount());
		terms.put("noShowChecks", campaign.isNoShowChecks());
		return terms;
	}

	private static Map<String, Object> paymentPlanTerms(ParticipantPayment payment) {
		Map<String, Object> plan = new TreeMap<>();
		plan.put("kind", payment.planKind().name());
		plan.put("date", Optional.ofNullable(payment.paymentDate()).map(LocalDate::toString).orElse(null));
		plan.put("day", payment.paymentDay());
		return plan;
	}

	private static Map<String, Object> zoneTerms(CampaignZone zone) {
		Map<String, Object> terms = new TreeMap<>();
		terms.put("scope", zone.getScope().name());
		terms.put("district", zone.getDistrict());
		terms.put("municipality", zone.getMunicipality());
		terms.put("vehicles", zone.getVehicles());
		terms.put("excluded", zone.excludedMunicipalities());
		return terms;
	}

	private static Map<String, Object> placeTerms(ScheduledPlace place) {
		Map<String, Object> terms = new TreeMap<>();
		terms.put("date", place.date().toString());
		terms.put("time", place.time().toString());
		terms.put("location", place.location());
		return terms;
	}

	private CampaignDto toDto(Campaign campaign) {
		Optional<FileReference> logo = Optional.ofNullable(campaign.getLogo());
		Optional<PlanSnapshot> plan = Optional.ofNullable(campaign.getPlan());
		ParticipantPayment payment = campaign.getPayment();
		VinylApplication vinyl = campaign.getVinyl();
		RemovalPlan removal = campaign.getRemoval();
		String agencyName = organizations.findById(campaign.getAgencyOrgId()).map(Organization::getName).orElse(null);
		return new CampaignDto(campaign.getId(), campaign.getAgencyOrgId(), agencyName, campaign.getAdvertiser().organizationId(),
				campaign.getAdvertiser().name(), campaign.getTitle(), logo.map(FileReference::fileId).orElse(null), logo.map(FileReference::url).orElse(null),
				payment.monthlyAmount().amount(), payment.amountPerVehicle().amount(),
				new PaymentPlanDto(payment.planKind(), payment.paymentDate(), payment.paymentDay()), payment.paidBy(),
				campaign.getPeriod().startsOn(), campaign.getPeriod().endsOn(), campaign.getVehiclesRequired(), campaign.getVehiclesConfirmed(),
				campaign.zones().stream()
						.map(zone -> new CampaignZoneDto(zone.getScope(), zone.getDistrict(), zone.getMunicipality(), zone.getVehicles(),
								zone.excludedMunicipalities()))
						.toList(),
				campaign.categories().stream().sorted().toList(), campaign.getAudience(), campaign.applicationTypes().stream().sorted().toList(),
				vinyl.interiorItemList(), vinyl.size(), vinyl.minDailyKm(), placeDto(campaign.getInstallation()),
				Optional.ofNullable(removal.schedule()).map(CampaignService::placeDto).orElse(null), Boolean.TRUE.equals(removal.byInstaller()),
				removal.conditions(), removal.claimDays(), vinyl.damagePolicy(), vinyl.installRuleList(), campaign.getConditions(), campaign.getStatus(),
				campaign.isEnrollmentClosed(), plan.map(PlanSnapshot::planName).orElse(null), plan.map(found -> found.feePerVehicle().amount()).orElse(null),
				campaign.isNoShowChecks(), Optional.ofNullable(campaign.getQuote()).map(text -> json.readValue(text, PricingQuoteDto.class)).orElse(null),
				campaigns.findLatestContract(campaign.getId()).map(this::snapshot).orElse(null), campaign.getCreatedAt(),
				Optional.ofNullable(campaign.getMilestones()).map(milestones -> milestones.publishedAt()).orElse(null), campaign.getVersion());
	}

	private ContractSnapshotDto snapshot(ContractRowDto row) {
		return new ContractSnapshotDto(row.getContractVersion(), json.readValue(row.getTerms(), TERMS_TYPE), row.getSha256(), row.getCreatedAt());
	}

	private static ScheduledPlaceDto placeDto(ScheduledPlace place) {
		return new ScheduledPlaceDto(place.date(), place.time(), place.location());
	}

	private static ScheduledPlace place(ScheduledPlaceRequest request) {
		return ScheduledPlace.of(request.date(), request.time(), request.location().strip());
	}

	private static List<String> districts(List<CampaignZoneRequest> zones) {
		return zones.stream().map(CampaignZoneRequest::district).map(CampaignService::blankToNull).filter(Objects::nonNull).distinct().toList();
	}

	private static LocalDate today() {
		return LocalDate.now(LISBON);
	}

	private static String blankToNull(String value) {
		return Optional.ofNullable(value).map(String::strip).filter(Predicate.not(String::isEmpty)).orElse(null);
	}

	private static void report(Map<String, String> problems, String field, boolean failed, String message) {
		if (failed) {
			problems.putIfAbsent(field, message);
		}
	}

	private record Advertiser(AdvertiserIdentity identity, Optional<FileReference> logo) {
	}

	private record Draft(AdvertiserIdentity advertiser, Optional<FileReference> advertiserLogo, DateRange period, int vehicles, ParticipantPayment payment,
			VinylApplication vinyl, ScheduledPlace installation, RemovalPlan removal, String quote) {
	}

}

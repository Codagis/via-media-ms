package com.br.backend.viamedia.campaign.entity;

import com.br.backend.viamedia.campaign.enums.ApplicationType;
import com.br.backend.viamedia.campaign.enums.CampaignAudience;
import com.br.backend.viamedia.campaign.enums.CampaignStatus;
import com.br.backend.viamedia.campaign.enums.ZoneScope;
import com.br.backend.viamedia.campaign.vo.AdvertiserIdentity;
import com.br.backend.viamedia.campaign.vo.CampaignMilestones;
import com.br.backend.viamedia.campaign.vo.ParticipantPayment;
import com.br.backend.viamedia.campaign.vo.PlanSnapshot;
import com.br.backend.viamedia.campaign.vo.RemovalPlan;
import com.br.backend.viamedia.campaign.vo.VinylApplication;
import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.commons.vo.DateRange;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.HexColor;
import com.br.backend.viamedia.commons.vo.ScheduledPlace;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Campanha de publicidade em viaturas criada por uma empresa de publicidade: anunciante, período,
 * vagas por zona, categorias de veículos, aplicação do vinil, pagamento aos participantes, marcações de
 * instalação e remoção e o plano de serviço em vigor na publicação. Controla o ciclo de vida desde o
 * rascunho até à conclusão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "campaign",
		indexes = {
				@Index(name = "ix_campaign_agency", columnList = "agency_org_id, status"),
				@Index(name = "ix_campaign_advertiser", columnList = "advertiser_org_id"),
				@Index(name = "ix_campaign_open", columnList = "starts_on"),
				@Index(name = "ix_campaign_status_dates", columnList = "status, starts_on, ends_on")
		})
public class Campaign extends AuditableEntity {

	@Column(name = "agency_org_id", nullable = false, updatable = false)
	private UUID agencyOrgId;

	@Embedded
	@AttributeOverride(name = "organizationId", column = @Column(name = "advertiser_org_id"))
	@AttributeOverride(name = "name", column = @Column(name = "advertiser_name", nullable = false, length = 200))
	private AdvertiserIdentity advertiser;

	@Column(name = "title", nullable = false, length = 200)
	private String title;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "logo_file_id"))
	@AttributeOverride(name = "url", column = @Column(name = "logo_url", length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference logo;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "brand_color", length = 7))
	private HexColor brandColor;

	@Column(name = "conditions", columnDefinition = "text")
	private String conditions;

	@Embedded
	private ParticipantPayment payment;

	@Embedded
	@AttributeOverride(name = "startsOn", column = @Column(name = "starts_on", nullable = false))
	@AttributeOverride(name = "endsOn", column = @Column(name = "ends_on", nullable = false))
	private DateRange period;

	@Column(name = "vehicles_required", nullable = false)
	private int vehiclesRequired;

	@Column(name = "vehicles_confirmed", nullable = false)
	private int vehiclesConfirmed;

	@Enumerated(EnumType.STRING)
	@Column(name = "audience", nullable = false, length = 15)
	private CampaignAudience audience = CampaignAudience.ALL;

	@Column(name = "enrollment_closed", nullable = false)
	private boolean enrollmentClosed;

	@Getter(AccessLevel.NONE)
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "campaign_category", joinColumns = @JoinColumn(name = "campaign_id", nullable = false))
	@Enumerated(EnumType.STRING)
	@Column(name = "category", nullable = false, length = 10)
	private Set<VehicleCategory> categories = new HashSet<>();

	@Getter(AccessLevel.NONE)
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "campaign_application_type", joinColumns = @JoinColumn(name = "campaign_id", nullable = false))
	@Enumerated(EnumType.STRING)
	@Column(name = "application_type", nullable = false, length = 25)
	private Set<ApplicationType> applicationTypes = new HashSet<>();

	@Embedded
	private VinylApplication vinyl;

	@Embedded
	@AttributeOverride(name = "date", column = @Column(name = "installation_date", nullable = false))
	@AttributeOverride(name = "time", column = @Column(name = "installation_time", nullable = false))
	@AttributeOverride(name = "location", column = @Column(name = "installation_location", nullable = false, length = 300))
	private ScheduledPlace installation;

	@Embedded
	private RemovalPlan removal = RemovalPlan.BY_PARTICIPANT;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 12)
	private CampaignStatus status = CampaignStatus.DRAFT;

	@Embedded
	private PlanSnapshot plan;

	@Column(name = "no_show_checks", nullable = false)
	private boolean noShowChecks;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "quote", columnDefinition = "jsonb")
	private String quote;

	@Embedded
	private CampaignMilestones milestones;

	@Column(name = "cancel_reason", length = 500)
	private String cancelReason;

	@Getter(AccessLevel.NONE)
	@OneToMany(mappedBy = "campaign", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<CampaignZone> zones = new ArrayList<>();

	public Campaign(UUID agencyOrgId, AdvertiserIdentity advertiser, String title, DateRange period, int vehiclesRequired,
			ParticipantPayment payment, VinylApplication vinyl, ScheduledPlace installation) {
		this.agencyOrgId = DomainGuard.notNull(agencyOrgId, "A empresa de publicidade");
		this.advertiser = DomainGuard.notNull(advertiser, "O anunciante");
		this.title = DomainGuard.maxLength(title, 200, "O título");
		this.period = DomainGuard.notNull(period, "O período");
		this.vehiclesRequired = DomainGuard.positive(vehiclesRequired, "O número de veículos");
		this.payment = DomainGuard.notNull(payment, "O pagamento aos participantes");
		this.vinyl = DomainGuard.notNull(vinyl, "A aplicação do vinil");
		this.installation = DomainGuard.notNull(installation, "A instalação");
	}

	public void revise(AdvertiserIdentity advertiser, String title, DateRange period, int vehiclesRequired, ParticipantPayment payment,
			VinylApplication vinyl, ScheduledPlace installation) {
		requireDraft();
		this.advertiser = DomainGuard.notNull(advertiser, "O anunciante");
		this.title = DomainGuard.maxLength(title, 200, "O título");
		this.period = DomainGuard.notNull(period, "O período");
		this.vehiclesRequired = DomainGuard.positive(vehiclesRequired, "O número de veículos");
		this.payment = DomainGuard.notNull(payment, "O pagamento aos participantes");
		this.vinyl = DomainGuard.notNull(vinyl, "A aplicação do vinil");
		this.installation = DomainGuard.notNull(installation, "A instalação");
	}

	public void price(String quote) {
		requireDraft();
		this.quote = DomainGuard.notBlank(quote, "O orçamento");
	}

	public void clearZones() {
		requireDraft();
		zones.clear();
	}

	public void describe(String conditions, FileReference logo, HexColor brandColor) {
		requireDraft();
		this.conditions = conditions;
		this.logo = logo;
		this.brandColor = brandColor;
	}

	public void target(Set<VehicleCategory> categories, Set<ApplicationType> applicationTypes, CampaignAudience audience) {
		requireDraft();
		DomainGuard.require(categories != null && !categories.isEmpty(), "Escolha pelo menos uma categoria de veículo.");
		DomainGuard.require(applicationTypes != null && !applicationTypes.isEmpty(), "Escolha pelo menos um local de aplicação.");
		this.categories.clear();
		this.categories.addAll(categories);
		this.applicationTypes.clear();
		this.applicationTypes.addAll(applicationTypes);
		this.audience = DomainGuard.notNull(audience, "O público");
	}

	public void planRemoval(RemovalPlan removal) {
		this.removal = DomainGuard.notNull(removal, "O plano de remoção");
	}

	public CampaignZone addZone(ZoneScope scope, String district, String municipality, int vehicles, List<String> excludedMunicipalities) {
		requireDraft();
		CampaignZone zone = new CampaignZone(this, scope, district, municipality, vehicles, excludedMunicipalities);
		zones.add(zone);
		return zone;
	}

	public void removeZone(CampaignZone zone) {
		requireDraft();
		zones.remove(zone);
	}

	public List<CampaignZone> zones() {
		return List.copyOf(zones);
	}

	public Set<VehicleCategory> categories() {
		return Set.copyOf(categories);
	}

	public Set<ApplicationType> applicationTypes() {
		return Set.copyOf(applicationTypes);
	}

	public void publish(PlanSnapshot plan, String quote, boolean noShowChecks) {
		DomainGuard.require(!zones.isEmpty(), "A campanha precisa de pelo menos uma zona.");
		DomainGuard.require(zonedVehicles() == vehiclesRequired, "As vagas das zonas têm de somar o número de veículos.");
		moveTo(CampaignStatus.PUBLISHED);
		this.plan = DomainGuard.notNull(plan, "O plano de serviço");
		this.quote = quote;
		this.noShowChecks = noShowChecks;
		this.milestones = timeline().published();
	}

	public void openEnrollment() {
		moveTo(CampaignStatus.OPEN);
		this.enrollmentClosed = false;
	}

	public void closeEnrollment() {
		this.enrollmentClosed = true;
	}

	public void confirmVehicle() {
		DomainGuard.require(vehiclesConfirmed < vehiclesRequired, "Todas as vagas já estão preenchidas.");
		this.vehiclesConfirmed++;
		fillWhenComplete();
	}

	public void releaseVehicle() {
		DomainGuard.require(vehiclesConfirmed > 0, "Não há veículos confirmados.");
		this.vehiclesConfirmed--;
		reopenWhenFilled();
	}

	public void beginInstallation() {
		moveTo(CampaignStatus.INSTALLING);
		this.enrollmentClosed = true;
	}

	public void activate() {
		moveTo(CampaignStatus.ACTIVE);
		this.milestones = timeline().started();
	}

	public void beginRemoval() {
		moveTo(CampaignStatus.REMOVING);
	}

	public void complete() {
		moveTo(CampaignStatus.COMPLETED);
		this.milestones = timeline().completed();
	}

	public void cancel(String reason) {
		this.cancelReason = DomainGuard.maxLength(DomainGuard.notBlank(reason, "O motivo do cancelamento"), 500, "O motivo do cancelamento");
		moveTo(CampaignStatus.CANCELLED);
		this.enrollmentClosed = true;
		this.milestones = timeline().cancelled();
	}

	public boolean acceptsEnrollments() {
		return status == CampaignStatus.OPEN && !enrollmentClosed;
	}

	private void fillWhenComplete() {
		if (vehiclesConfirmed < vehiclesRequired) {
			return;
		}
		moveTo(CampaignStatus.FILLED);
		this.milestones = timeline().filled();
	}

	private void reopenWhenFilled() {
		if (status != CampaignStatus.FILLED) {
			return;
		}
		moveTo(CampaignStatus.OPEN);
	}

	private int zonedVehicles() {
		return zones.stream().mapToInt(CampaignZone::getVehicles).sum();
	}

	private void moveTo(CampaignStatus target) {
		this.status = status.transitionTo(target);
	}

	private void requireDraft() {
		DomainGuard.require(status == CampaignStatus.DRAFT, "Só é possível alterar uma campanha em rascunho.");
	}

	private CampaignMilestones timeline() {
		return Objects.requireNonNullElse(milestones, CampaignMilestones.NONE);
	}

	@PrePersist
	@PreUpdate
	private void verifyInvariants() {
		DomainGuard.require(!installation.date().isAfter(period.endsOn()), "A instalação tem de ser antes do fim da campanha.");
		DomainGuard.require(vehiclesConfirmed >= 0 && vehiclesConfirmed <= vehiclesRequired, "Os veículos confirmados excedem as vagas.");
	}

}

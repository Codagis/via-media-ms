package com.br.backend.viamedia.campaign.entity;

import com.br.backend.viamedia.campaign.enums.CampaignVehicleStatus;
import com.br.backend.viamedia.campaign.enums.ConfirmationAnswer;
import com.br.backend.viamedia.campaign.vo.AllocatedVehicle;
import com.br.backend.viamedia.campaign.vo.AttendanceConfirmation;
import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.DateRange;
import com.br.backend.viamedia.commons.vo.Distance;
import com.br.backend.viamedia.commons.vo.ScheduledPlace;
import com.br.backend.viamedia.organization.enums.DamagePolicy;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

/**
 * Veículo alocado a uma campanha: a reserva das datas, a marcação na oficina, a confirmação de
 * presença 72/48/24 horas antes, a instalação, a execução com quilometragem e a remoção. A base de
 * dados impede que o mesmo veículo seja reservado em duas campanhas com datas sobrepostas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "campaign_vehicle",
		indexes = {
				@Index(name = "ix_campaign_vehicle_campaign", columnList = "campaign_id, status"),
				@Index(name = "ix_campaign_vehicle_organization", columnList = "organization_id, status"),
				@Index(name = "ix_campaign_vehicle_vehicle", columnList = "vehicle_id"),
				@Index(name = "ix_campaign_vehicle_driver", columnList = "driver_id, status"),
				@Index(name = "ix_campaign_vehicle_offer", columnList = "offer_id"),
				@Index(name = "ix_campaign_vehicle_zone", columnList = "zone_id"),
				@Index(name = "ix_campaign_vehicle_substitute", columnList = "substitute_of_id"),
				@Index(name = "ix_campaign_vehicle_slot", columnList = "slot_date, slot_time")
		})
public class CampaignVehicle extends AuditableEntity {

	@Column(name = "campaign_id", nullable = false, updatable = false)
	private UUID campaignId;

	@Column(name = "offer_id", nullable = false, updatable = false)
	private UUID offerId;

	@Column(name = "organization_id", nullable = false, updatable = false)
	private UUID organizationId;

	@Embedded
	@AttributeOverride(name = "vehicleId", column = @Column(name = "vehicle_id", nullable = false, updatable = false))
	@AttributeOverride(name = "plate.value", column = @Column(name = "plate", nullable = false, updatable = false, length = 8))
	@AttributeOverride(name = "label", column = @Column(name = "vehicle_label", nullable = false, updatable = false, length = 150))
	@AttributeOverride(name = "category", column = @Column(name = "category", nullable = false, updatable = false, length = 10))
	private AllocatedVehicle vehicle;

	@Column(name = "zone_id", nullable = false, updatable = false)
	private UUID zoneId;

	@Column(name = "driver_id")
	private UUID driverId;

	@Column(name = "substitute_of_id", updatable = false)
	private UUID substituteOfId;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 25)
	private CampaignVehicleStatus status = CampaignVehicleStatus.RESERVED;

	@Column(name = "status_changed_at", nullable = false)
	private Instant statusChangedAt;

	@Column(name = "by_fleet", nullable = false, updatable = false)
	private boolean byFleet;

	@Column(name = "via_fleet", nullable = false, updatable = false)
	private boolean viaFleet;

	@Enumerated(EnumType.STRING)
	@Column(name = "damage_policy", nullable = false, length = 20)
	private DamagePolicy damagePolicy;

	@Embedded
	@AttributeOverride(name = "date", column = @Column(name = "slot_date", nullable = false))
	@AttributeOverride(name = "time", column = @Column(name = "slot_time", nullable = false))
	@AttributeOverride(name = "location", column = @Column(name = "slot_location", nullable = false, length = 300))
	private ScheduledPlace slot;

	@Embedded
	@AttributeOverride(name = "startsOn", column = @Column(name = "booked_from", nullable = false))
	@AttributeOverride(name = "endsOn", column = @Column(name = "booked_to", nullable = false))
	private DateRange booking;

	@Embedded
	private AttendanceConfirmation confirmation;

	@Column(name = "installed_at")
	private Instant installedAt;

	@Column(name = "removed_at")
	private Instant removedAt;

	@Column(name = "claim_deadline")
	private Instant claimDeadline;

	@Embedded
	@AttributeOverride(name = "kilometers", column = @Column(name = "km_total", nullable = false, precision = 12, scale = 2))
	private Distance kmTotal = Distance.ZERO;

	public CampaignVehicle(Offer offer, AllocatedVehicle vehicle, CampaignZone zone, ScheduledPlace slot, DateRange booking, DamagePolicy damagePolicy, boolean byFleet, boolean viaFleet) {
		DomainGuard.require(offer.isActive(), "A oferta não está ativa.");
		this.campaignId = offer.getCampaignId();
		this.offerId = offer.getId();
		this.organizationId = offer.getOrganizationId();
		this.vehicle = DomainGuard.notNull(vehicle, "O veículo");
		this.zoneId = DomainGuard.notNull(zone, "A zona").getId();
		this.slot = DomainGuard.notNull(slot, "A marcação");
		this.booking = DomainGuard.notNull(booking, "As datas da reserva");
		this.damagePolicy = DomainGuard.notNull(damagePolicy, "A política de danos");
		this.byFleet = byFleet;
		this.viaFleet = viaFleet;
		this.statusChangedAt = now();
	}

	public void assignDriver(UUID driverId) {
		this.driverId = DomainGuard.notNull(driverId, "O motorista");
	}

	public void markAsSubstituteOf(CampaignVehicle original) {
		DomainGuard.require(!original.equals(this), "Um veículo não pode substituir-se a si próprio.");
		this.substituteOfId = original.getId();
	}

	public void requestConfirmation() {
		moveTo(CampaignVehicleStatus.AWAITING_CONFIRMATION);
		this.confirmation = AttendanceConfirmation.requestedNow();
	}

	public void answerConfirmation(ConfirmationAnswer answer) {
		DomainGuard.notNull(confirmation, "O pedido de confirmação");
		this.confirmation = confirmation.answered(DomainGuard.notNull(answer, "A resposta"));
		moveTo(answer.getVehicleOutcome());
	}

	public void sendFinalReminder() {
		DomainGuard.require(status == CampaignVehicleStatus.CONFIRMED, "O lembrete final só se envia a veículos confirmados.");
		this.confirmation = Objects.requireNonNullElseGet(confirmation, AttendanceConfirmation::requestedNow).finalReminderSent();
	}

	public void confirmFinal() {
		moveTo(CampaignVehicleStatus.FINAL_CONFIRMED);
	}

	public void markInstalled() {
		moveTo(CampaignVehicleStatus.INSTALLED);
		this.installedAt = now();
	}

	public void activate() {
		moveTo(CampaignVehicleStatus.ACTIVE);
	}

	public void reportIncident() {
		moveTo(CampaignVehicleStatus.INCIDENT);
	}

	public void resumeAfterIncident() {
		DomainGuard.require(status == CampaignVehicleStatus.INCIDENT, "O veículo não tem um incidente aberto.");
		moveTo(CampaignVehicleStatus.ACTIVE);
	}

	public void markRemoved(int claimDays) {
		moveTo(CampaignVehicleStatus.REMOVED);
		this.removedAt = now();
		this.claimDeadline = removedAt.plus(Duration.ofDays(DomainGuard.notNegative(claimDays, "Os dias para reclamar")));
	}

	public void complete() {
		moveTo(CampaignVehicleStatus.COMPLETED);
	}

	public void release() {
		moveTo(CampaignVehicleStatus.RELEASED);
	}

	public void markNoShow() {
		moveTo(CampaignVehicleStatus.NO_SHOW);
	}

	public void rejectForDamage() {
		moveTo(CampaignVehicleStatus.REJECTED_DAMAGE);
	}

	public void addDistance(Distance distance) {
		DomainGuard.require(status == CampaignVehicleStatus.ACTIVE, "Só veículos ativos acumulam quilómetros.");
		this.kmTotal = kmTotal.plus(distance);
	}

	public boolean occupiesVehicle() {
		return status.isSlotHolding();
	}

	private void moveTo(CampaignVehicleStatus target) {
		this.status = status.transitionTo(target);
		this.statusChangedAt = now();
	}

	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}

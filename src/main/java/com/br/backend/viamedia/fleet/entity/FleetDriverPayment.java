package com.br.backend.viamedia.fleet.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.ActorStamp;
import com.br.backend.viamedia.commons.vo.Money;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

/**
 * Registo do repasse pago por uma frota a um motorista num mês de uma campanha. O dinheiro circula
 * fora da plataforma; o registo serve de prova e de base aos problemas de pagamento.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "fleet_driver_payment",
		uniqueConstraints = @UniqueConstraint(name = "uq_fleet_driver_payment", columnNames = { "driver_user_id", "campaign_id", "reference_month" }),
		indexes = {
				@Index(name = "ix_fleet_driver_payment_fleet", columnList = "fleet_org_id, reference_month"),
				@Index(name = "ix_fleet_driver_payment_campaign", columnList = "campaign_id")
		})
public class FleetDriverPayment extends AuditableEntity {

	@Column(name = "fleet_org_id", nullable = false, updatable = false)
	private UUID fleetOrgId;

	@Column(name = "driver_user_id", nullable = false, updatable = false)
	private UUID driverUserId;

	@Column(name = "campaign_id", nullable = false, updatable = false)
	private UUID campaignId;

	@Column(name = "reference_month", nullable = false, updatable = false)
	private LocalDate referenceMonth;

	@Embedded
	@AttributeOverride(name = "amount", column = @Column(name = "amount", nullable = false, precision = 10, scale = 2))
	private Money amount;

	@Embedded
	@AttributeOverride(name = "actorId", column = @Column(name = "paid_by", nullable = false))
	@AttributeOverride(name = "occurredAt", column = @Column(name = "paid_at", nullable = false))
	private ActorStamp paid;

	public FleetDriverPayment(UUID fleetOrgId, UUID driverUserId, UUID campaignId, YearMonth month, Money amount, UUID paidBy) {
		this.fleetOrgId = DomainGuard.notNull(fleetOrgId, "A frota");
		this.driverUserId = DomainGuard.notNull(driverUserId, "O motorista");
		this.campaignId = DomainGuard.notNull(campaignId, "A campanha");
		this.referenceMonth = DomainGuard.notNull(month, "O mês").atDay(1);
		this.amount = DomainGuard.notNull(amount, "O valor");
		this.paid = ActorStamp.now(paidBy);
	}

	public YearMonth month() {
		return YearMonth.from(referenceMonth);
	}

}

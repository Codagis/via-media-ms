package com.br.backend.viamedia.plan.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.Money;
import com.br.backend.viamedia.plan.enums.PlanChargeStatus;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Cobrança da Via Media a uma empresa de publicidade por uma prestação de uma campanha: veículos ativos
 * multiplicados pelo preço do plano e pelos meses da prestação. O nome e o preço do plano ficam
 * fotografados no momento da cobrança.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "plan_charge",
		uniqueConstraints = @UniqueConstraint(name = "uq_plan_charge", columnNames = { "campaign_id", "installment" }),
		indexes = @Index(name = "ix_plan_charge_agency", columnList = "agency_org_id, status, due_on"))
public class PlanCharge extends AuditableEntity {

	@Column(name = "agency_org_id", nullable = false)
	private UUID agencyOrgId;

	@Column(name = "campaign_id", nullable = false)
	private UUID campaignId;

	@Column(name = "plan_id")
	private UUID planId;

	@Column(name = "plan_name", nullable = false, length = 80)
	private String planName;

	@Column(name = "installment", nullable = false)
	private short installment;

	@Column(name = "vehicles", nullable = false)
	private int vehicles;

	@Column(name = "months", nullable = false)
	private short months;

	@Embedded
	@AttributeOverride(name = "amount", column = @Column(name = "price_per_vehicle", nullable = false, precision = 10, scale = 2))
	private Money pricePerVehicle;

	@Embedded
	@AttributeOverride(name = "amount", column = @Column(name = "amount", nullable = false, precision = 12, scale = 2))
	private Money amount;

	@Column(name = "due_on", nullable = false)
	private LocalDate dueOn;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private PlanChargeStatus status = PlanChargeStatus.PENDING;

	@Column(name = "paid_at")
	private Instant paidAt;

	public PlanCharge(UUID agencyOrgId, UUID campaignId, ServicePlan plan, short installment, int vehicles, short months, LocalDate dueOn) {
		this.agencyOrgId = DomainGuard.notNull(agencyOrgId, "A empresa de publicidade");
		this.campaignId = DomainGuard.notNull(campaignId, "A campanha");
		this.planId = plan.getId();
		this.planName = plan.getName();
		this.installment = (short) DomainGuard.positive(installment, "A prestação");
		this.vehicles = DomainGuard.notNegative(vehicles, "O número de veículos");
		this.months = (short) DomainGuard.positive(months, "O número de meses");
		this.pricePerVehicle = plan.getPricePerVehicle();
		this.amount = pricePerVehicle.times(vehicles).times(months);
		this.dueOn = DomainGuard.notNull(dueOn, "A data de vencimento");
	}

	public void markPaid() {
		this.status = status.transitionTo(PlanChargeStatus.PAID);
		this.paidAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	public boolean isOverdue(LocalDate today) {
		return status == PlanChargeStatus.PENDING && today.isAfter(dueOn);
	}

}

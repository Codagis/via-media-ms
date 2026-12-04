package com.br.backend.viamedia.fleet.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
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

import java.util.UUID;

/**
 * Valor mensal que uma frota repassa aos seus motoristas por cada veículo numa campanha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "fleet_repasse_rate",
		uniqueConstraints = @UniqueConstraint(name = "uq_fleet_repasse_rate", columnNames = { "fleet_org_id", "campaign_id" }),
		indexes = @Index(name = "ix_fleet_repasse_rate_campaign", columnList = "campaign_id"))
public class FleetRepasseRate extends AuditableEntity {

	@Column(name = "fleet_org_id", nullable = false, updatable = false)
	private UUID fleetOrgId;

	@Column(name = "campaign_id", nullable = false, updatable = false)
	private UUID campaignId;

	@Embedded
	@AttributeOverride(name = "amount", column = @Column(name = "monthly_amount", nullable = false, precision = 10, scale = 2))
	private Money monthlyAmount;

	public FleetRepasseRate(UUID fleetOrgId, UUID campaignId, Money monthlyAmount) {
		this.fleetOrgId = DomainGuard.notNull(fleetOrgId, "A frota");
		this.campaignId = DomainGuard.notNull(campaignId, "A campanha");
		change(monthlyAmount);
	}

	public void change(Money monthlyAmount) {
		this.monthlyAmount = DomainGuard.notNull(monthlyAmount, "O valor mensal");
	}

}

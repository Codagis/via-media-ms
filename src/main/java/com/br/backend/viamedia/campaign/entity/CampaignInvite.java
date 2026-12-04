package com.br.backend.viamedia.campaign.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.enums.InviteStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Convite de uma frota a um dos seus motoristas para levar um veículo a uma campanha. O motorista
 * aceita ou recusa no app.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "campaign_invite",
		indexes = {
				@Index(name = "ux_campaign_invite_pending", columnList = "campaign_id, vehicle_id", unique = true),
				@Index(name = "ix_campaign_invite_user", columnList = "user_id, status"),
				@Index(name = "ix_campaign_invite_fleet", columnList = "fleet_org_id, campaign_id")
		})
public class CampaignInvite extends AuditableEntity {

	@Column(name = "campaign_id", nullable = false, updatable = false)
	private UUID campaignId;

	@Column(name = "fleet_org_id", nullable = false, updatable = false)
	private UUID fleetOrgId;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(name = "vehicle_id", nullable = false, updatable = false)
	private UUID vehicleId;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private InviteStatus status = InviteStatus.PENDING;

	@Column(name = "answered_at")
	private Instant answeredAt;

	public CampaignInvite(UUID campaignId, UUID fleetOrgId, UUID userId, UUID vehicleId) {
		this.campaignId = DomainGuard.notNull(campaignId, "A campanha");
		this.fleetOrgId = DomainGuard.notNull(fleetOrgId, "A frota");
		this.userId = DomainGuard.notNull(userId, "O motorista");
		this.vehicleId = DomainGuard.notNull(vehicleId, "O veículo");
	}

	public void accept() {
		answer(InviteStatus.ACCEPTED);
	}

	public void decline() {
		answer(InviteStatus.DECLINED);
	}

	private void answer(InviteStatus answer) {
		this.status = status.transitionTo(answer);
		this.answeredAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}

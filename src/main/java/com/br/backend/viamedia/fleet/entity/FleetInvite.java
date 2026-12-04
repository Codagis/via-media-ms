package com.br.backend.viamedia.fleet.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.enums.InviteStatus;
import com.br.backend.viamedia.fleet.enums.FleetInviteKind;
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
 * Convite de uma frota a um motorista já registado: transferência de um motorista de outra frota ou
 * ligação de um motorista independente. O motorista aceita ou recusa no app.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "fleet_invite",
		indexes = {
				@Index(name = "ux_fleet_invite_pending", columnList = "user_id, fleet_org_id", unique = true),
				@Index(name = "ix_fleet_invite_fleet", columnList = "fleet_org_id, status")
		})
public class FleetInvite extends AuditableEntity {

	@Enumerated(EnumType.STRING)
	@Column(name = "kind", nullable = false, updatable = false, length = 10)
	private FleetInviteKind kind;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(name = "fleet_org_id", nullable = false, updatable = false)
	private UUID fleetOrgId;

	@Column(name = "from_org_id", updatable = false)
	private UUID fromOrgId;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private InviteStatus status = InviteStatus.PENDING;

	@Column(name = "answered_at")
	private Instant answeredAt;

	public FleetInvite(FleetInviteKind kind, UUID userId, UUID fleetOrgId, UUID fromOrgId) {
		this.kind = DomainGuard.notNull(kind, "O tipo de convite");
		this.userId = DomainGuard.notNull(userId, "O motorista");
		this.fleetOrgId = DomainGuard.notNull(fleetOrgId, "A frota");
		this.fromOrgId = fromOrgId;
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

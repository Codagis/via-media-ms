package com.br.backend.viamedia.fleet.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import com.br.backend.viamedia.fleet.enums.FleetInvitationStatus;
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

import java.time.Instant;
import java.util.UUID;

/**
 * Convite de uma frota a um motorista ainda sem conta, enviado por link de registo. Guarda apenas o
 * hash do token e expira na data indicada.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "fleet_invitation", indexes = @Index(name = "ix_fleet_invitation_fleet", columnList = "fleet_org_id, status"))
public class FleetInvitation extends AuditableEntity {

	@Column(name = "fleet_org_id", nullable = false, updatable = false)
	private UUID fleetOrgId;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "contact_email", length = 254))
	private EmailAddress contactEmail;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "token_hash", nullable = false, unique = true, length = 64))
	private Sha256Digest tokenHash;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private FleetInvitationStatus status = FleetInvitationStatus.PENDING;

	@Column(name = "accepted_user_id")
	private UUID acceptedUserId;

	public FleetInvitation(UUID fleetOrgId, EmailAddress contactEmail, Sha256Digest tokenHash, Instant expiresAt) {
		this.fleetOrgId = DomainGuard.notNull(fleetOrgId, "A frota");
		this.contactEmail = contactEmail;
		this.tokenHash = DomainGuard.notNull(tokenHash, "O token");
		this.expiresAt = DomainGuard.notNull(expiresAt, "A validade");
	}

	public void accept(UUID userId) {
		DomainGuard.require(Instant.now().isBefore(expiresAt), "O convite expirou.");
		this.status = status.transitionTo(FleetInvitationStatus.ACCEPTED);
		this.acceptedUserId = DomainGuard.notNull(userId, "O motorista");
	}

	public void expire() {
		this.status = status.transitionTo(FleetInvitationStatus.EXPIRED);
	}

}

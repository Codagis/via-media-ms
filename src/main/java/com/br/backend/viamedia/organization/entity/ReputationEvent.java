package com.br.backend.viamedia.organization.entity;

import com.br.backend.viamedia.commons.entity.CreatedEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.util.UUID;

/**
 * Evento do histórico de reputação de uma conta: a variação aplicada, o motivo e a campanha que a
 * originou, quando existe.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@Immutable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "reputation_event", indexes = @Index(name = "ix_reputation_event_org", columnList = "organization_id, created_at DESC"))
public class ReputationEvent extends CreatedEntity {

	@Column(name = "organization_id", nullable = false)
	private UUID organizationId;

	@Column(name = "delta", nullable = false)
	private short delta;

	@Column(name = "reason", nullable = false, length = 300)
	private String reason;

	@Column(name = "campaign_id")
	private UUID campaignId;

	public ReputationEvent(UUID organizationId, short delta, String reason, UUID campaignId) {
		DomainGuard.require(delta != 0, "A variação de reputação não pode ser zero.");
		this.organizationId = DomainGuard.notNull(organizationId, "A conta");
		this.delta = delta;
		this.reason = DomainGuard.maxLength(reason, 300, "O motivo");
		this.campaignId = campaignId;
	}

}

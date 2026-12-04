package com.br.backend.viamedia.fleet.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.ActorStamp;
import com.br.backend.viamedia.fleet.enums.ChangeRequestStatus;
import com.br.backend.viamedia.fleet.enums.ChangeRequestTarget;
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

import java.util.UUID;

/**
 * Pedido de um motorista para mudar o tipo de conta (de independente para frota ou o inverso), tratado
 * manualmente pela Via Media. Só pode existir um pedido pendente por pessoa.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "change_request",
		indexes = {
				@Index(name = "ux_change_request_pending", columnList = "user_id", unique = true),
				@Index(name = "ix_change_request_status", columnList = "status, created_at")
		})
public class ChangeRequest extends AuditableEntity {

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(name = "organization_id", nullable = false, updatable = false)
	private UUID organizationId;

	@Enumerated(EnumType.STRING)
	@Column(name = "target", nullable = false, updatable = false, length = 15)
	private ChangeRequestTarget target;

	@Column(name = "note", nullable = false, length = 1000)
	private String note;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private ChangeRequestStatus status = ChangeRequestStatus.PENDING;

	@Column(name = "resolution", length = 1000)
	private String resolution;

	@Embedded
	@AttributeOverride(name = "actorId", column = @Column(name = "resolved_by"))
	@AttributeOverride(name = "occurredAt", column = @Column(name = "resolved_at"))
	private ActorStamp resolved;

	public ChangeRequest(UUID userId, UUID organizationId, ChangeRequestTarget target, String note) {
		this.userId = DomainGuard.notNull(userId, "A pessoa");
		this.organizationId = DomainGuard.notNull(organizationId, "A organização");
		this.target = DomainGuard.notNull(target, "O tipo pretendido");
		this.note = DomainGuard.maxLength(note, 1000, "A justificação");
	}

	public void resolve(UUID reviewer, String resolution) {
		this.status = status.transitionTo(ChangeRequestStatus.DONE);
		this.resolution = DomainGuard.maxLength(resolution, 1000, "A resposta");
		this.resolved = ActorStamp.now(reviewer);
	}

}

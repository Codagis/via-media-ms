package com.br.backend.viamedia.campaign.entity;

import com.br.backend.viamedia.campaign.enums.WithdrawalStatus;
import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.ActorStamp;
import com.br.backend.viamedia.commons.vo.FileReference;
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
 * Pedido de desistência de um participante de uma campanha, com a justificação, o anexo opcional
 * guardado na nuvem e a decisão da Via Media (aceitar, advertir, suspender ou bloquear).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "withdrawal",
		indexes = {
				@Index(name = "ux_withdrawal_pending", columnList = "campaign_vehicle_id", unique = true),
				@Index(name = "ix_withdrawal_status", columnList = "status, created_at"),
				@Index(name = "ix_withdrawal_user", columnList = "user_id")
		})
public class Withdrawal extends AuditableEntity {

	@Column(name = "campaign_vehicle_id", nullable = false, updatable = false)
	private UUID campaignVehicleId;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(name = "reason", nullable = false, length = 2000)
	private String reason;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "attachment_file_id"))
	@AttributeOverride(name = "url", column = @Column(name = "attachment_url", length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference attachment;

	@Column(name = "declaration", columnDefinition = "text")
	private String declaration;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private WithdrawalStatus status = WithdrawalStatus.PENDING;

	@Column(name = "decision_note", length = 1000)
	private String decisionNote;

	@Embedded
	@AttributeOverride(name = "actorId", column = @Column(name = "decided_by"))
	@AttributeOverride(name = "occurredAt", column = @Column(name = "decided_at"))
	private ActorStamp decided;

	public Withdrawal(UUID campaignVehicleId, UUID userId, String reason, FileReference attachment, String declaration) {
		this.campaignVehicleId = DomainGuard.notNull(campaignVehicleId, "O veículo da campanha");
		this.userId = DomainGuard.notNull(userId, "A pessoa");
		this.reason = DomainGuard.maxLength(reason, 2000, "O motivo");
		this.attachment = attachment;
		this.declaration = declaration;
	}

	public void decide(WithdrawalStatus outcome, UUID reviewer, String note) {
		this.status = status.transitionTo(outcome);
		this.decisionNote = DomainGuard.optionalMaxLength(note, 1000, "A nota da decisão");
		this.decided = ActorStamp.now(reviewer);
	}

}

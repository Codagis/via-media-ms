package com.br.backend.viamedia.payment.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.ActorStamp;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.payment.enums.IssueEvent;
import com.br.backend.viamedia.payment.enums.IssueKind;
import com.br.backend.viamedia.payment.enums.IssueReason;
import com.br.backend.viamedia.payment.enums.IssueSide;
import com.br.backend.viamedia.payment.enums.IssueStatus;
import com.br.backend.viamedia.payment.vo.StatusActor;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Problema reportado sobre um pagamento (recibo, valor a receber ou repasse de frota): uma conversa
 * entre quem reporta, quem paga e a Via Media, que pode ser escalada e termina com uma resolução. Só
 * pode existir um problema em aberto por pagamento.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "payment_issue",
		indexes = {
				@Index(name = "ux_payment_issue_open", columnList = "kind, target_id", unique = true),
				@Index(name = "ix_payment_issue_campaign", columnList = "campaign_id"),
				@Index(name = "ix_payment_issue_status", columnList = "status, created_at")
		})
public class PaymentIssue extends AuditableEntity {

	@Enumerated(EnumType.STRING)
	@Column(name = "kind", nullable = false, updatable = false, length = 15)
	private IssueKind kind;

	@Column(name = "target_id", nullable = false, updatable = false)
	private UUID targetId;

	@Column(name = "campaign_id", nullable = false, updatable = false)
	private UUID campaignId;

	@Enumerated(EnumType.STRING)
	@Column(name = "reason", nullable = false, length = 20)
	private IssueReason reason;

	@Column(name = "note", length = 2000)
	private String note;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private IssueStatus status = IssueStatus.OPEN;

	@Enumerated(EnumType.STRING)
	@Column(name = "opened_by_side", nullable = false, updatable = false, length = 10)
	private IssueSide openedBySide;

	@Column(name = "opened_by", nullable = false, updatable = false)
	private UUID openedBy;

	@Embedded
	@AttributeOverride(name = "actorId", column = @Column(name = "escalated_by"))
	@AttributeOverride(name = "occurredAt", column = @Column(name = "escalated_at"))
	private ActorStamp escalated;

	@Embedded
	@AttributeOverride(name = "actorId", column = @Column(name = "resolved_by"))
	@AttributeOverride(name = "occurredAt", column = @Column(name = "resolved_at"))
	private ActorStamp resolved;

	@Column(name = "resolution_note", length = 2000)
	private String resolutionNote;

	@Getter(AccessLevel.NONE)
	@OrderBy("createdAt ASC")
	@OneToMany(mappedBy = "issue", cascade = CascadeType.ALL)
	private List<PaymentIssueMessage> messages = new ArrayList<>();

	public PaymentIssue(IssueKind kind, UUID targetId, UUID campaignId, IssueReason reason, String note, IssueSide openedBySide, UUID openedBy) {
		this.kind = DomainGuard.notNull(kind, "O tipo de pagamento");
		this.targetId = DomainGuard.notNull(targetId, "O pagamento");
		this.campaignId = DomainGuard.notNull(campaignId, "A campanha");
		this.reason = DomainGuard.notNull(reason, "O motivo");
		this.note = DomainGuard.optionalMaxLength(note, 2000, "A descrição");
		this.openedBySide = DomainGuard.notNull(openedBySide, "O lado de quem abre");
		this.openedBy = DomainGuard.notNull(openedBy, "Quem abre");
	}

	public PaymentIssueMessage reply(StatusActor author, IssueSide side, String text, FileReference attachment) {
		requireOpen();
		PaymentIssueMessage message = new PaymentIssueMessage(this, author, side, text, attachment, null);
		messages.add(message);
		this.status = side.getStatusAfterReply();
		return message;
	}

	public void escalate(StatusActor actor) {
		requireOpen();
		DomainGuard.require(escalated == null, "O problema já foi escalado.");
		this.escalated = ActorStamp.now(actor.id());
		this.status = IssueStatus.ESCALATED;
		messages.add(new PaymentIssueMessage(this, actor, IssueSide.PLATFORM, "Problema escalado para a Via Media.", null, IssueEvent.ESCALATED));
	}

	public void resolve(StatusActor actor, String resolutionNote) {
		requireOpen();
		this.resolutionNote = DomainGuard.maxLength(resolutionNote, 2000, "A resolução");
		this.resolved = ActorStamp.now(actor.id());
		this.status = IssueStatus.RESOLVED;
		messages.add(new PaymentIssueMessage(this, actor, IssueSide.PLATFORM, this.resolutionNote, null, IssueEvent.RESOLVED));
	}

	public List<PaymentIssueMessage> messages() {
		return List.copyOf(messages);
	}

	private void requireOpen() {
		DomainGuard.require(!status.isClosed(), "O problema já está resolvido.");
	}

}

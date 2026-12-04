package com.br.backend.viamedia.document.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.ActorStamp;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.document.enums.DocumentKind;
import com.br.backend.viamedia.document.enums.DocumentOwnerType;
import com.br.backend.viamedia.document.enums.DocumentStatus;
import com.br.backend.viamedia.document.vo.AutomatedCheck;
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

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Documento submetido à plataforma (certificado de matrícula, cartão de cidadão, certidão permanente
 * ou identificação do gerente), com a frente e o verso guardados na nuvem. Passa pela verificação
 * automática e, quando necessário, pela revisão manual da Via Media.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "document",
		indexes = {
				@Index(name = "ix_document_owner", columnList = "owner_type, owner_id, kind"),
				@Index(name = "ix_document_organization", columnList = "organization_id"),
				@Index(name = "ix_document_review_queue", columnList = "created_at")
		})
public class PlatformDocument extends AuditableEntity {

	private static final BigDecimal AUTO_APPROVAL_SCORE = BigDecimal.valueOf(85);

	@Enumerated(EnumType.STRING)
	@Column(name = "owner_type", nullable = false, updatable = false, length = 15)
	private DocumentOwnerType ownerType;

	@Column(name = "owner_id", nullable = false, updatable = false)
	private UUID ownerId;

	@Column(name = "organization_id", nullable = false, updatable = false)
	private UUID organizationId;

	@Enumerated(EnumType.STRING)
	@Column(name = "kind", nullable = false, updatable = false, length = 25)
	private DocumentKind kind;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "front_file_id", nullable = false))
	@AttributeOverride(name = "url", column = @Column(name = "front_url", nullable = false, length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference front;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "back_file_id"))
	@AttributeOverride(name = "url", column = @Column(name = "back_url", length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference back;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 15)
	private DocumentStatus status = DocumentStatus.UPLOADED;

	@Embedded
	private AutomatedCheck automatedCheck;

	@Column(name = "review_note", length = 500)
	private String reviewNote;

	@Embedded
	@AttributeOverride(name = "actorId", column = @Column(name = "reviewed_by"))
	@AttributeOverride(name = "occurredAt", column = @Column(name = "reviewed_at"))
	private ActorStamp reviewed;

	public PlatformDocument(DocumentOwnerType ownerType, UUID ownerId, UUID organizationId, DocumentKind kind, FileReference front, FileReference back) {
		this.ownerType = DomainGuard.notNull(ownerType, "O tipo de titular");
		this.ownerId = DomainGuard.notNull(ownerId, "O titular");
		this.organizationId = DomainGuard.notNull(organizationId, "A organização");
		this.kind = DomainGuard.notNull(kind, "O tipo de documento");
		this.front = DomainGuard.notNull(front, "A frente do documento");
		this.back = back;
	}

	public void startVerification() {
		this.status = status.transitionTo(DocumentStatus.VERIFYING);
	}

	public void recordAutomatedCheck(AutomatedCheck check) {
		this.status = status.transitionTo(DocumentStatus.MANUAL_REVIEW);
		this.automatedCheck = DomainGuard.notNull(check, "O resultado da verificação");
	}

	public boolean qualifiesForAutoApproval() {
		return automatedCheck != null && automatedCheck.passes(AUTO_APPROVAL_SCORE);
	}

	public void approve(UUID reviewer) {
		review(DocumentStatus.APPROVED, reviewer, null);
	}

	public void reject(UUID reviewer, String reason) {
		review(DocumentStatus.REJECTED, reviewer, DomainGuard.notBlank(reason, "O motivo da recusa"));
	}

	private void review(DocumentStatus outcome, UUID reviewer, String note) {
		this.status = status.transitionTo(outcome);
		this.reviewNote = DomainGuard.optionalMaxLength(note, 500, "A nota da revisão");
		this.reviewed = ActorStamp.now(reviewer);
	}

}

package com.br.backend.viamedia.moderation.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.moderation.enums.AccountAlertKind;
import com.br.backend.viamedia.moderation.vo.Appeal;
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
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Alerta de suspensão ou bloqueio definitivo enviado a uma pessoa pela Via Media: o motivo, a mensagem
 * completa, o prazo para corrigir, a prova de que a pessoa o viu e o eventual recurso.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "account_alert",
		indexes = {
				@Index(name = "ix_account_alert_user", columnList = "user_id, created_at DESC"),
				@Index(name = "ix_account_alert_active", columnList = "user_id"),
				@Index(name = "ix_account_alert_appeal_pending", columnList = "appeal_submitted_at")
		})
public class AccountAlert extends AuditableEntity {

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Enumerated(EnumType.STRING)
	@Column(name = "kind", nullable = false, updatable = false, length = 10)
	private AccountAlertKind kind;

	@Column(name = "reason", nullable = false, length = 300)
	private String reason;

	@Column(name = "message", nullable = false, columnDefinition = "text")
	private String message;

	@Column(name = "deadline")
	private LocalDate deadline;

	@Column(name = "sent_by", nullable = false, updatable = false)
	private UUID sentBy;

	@Column(name = "seen_at")
	private Instant seenAt;

	@Column(name = "active", nullable = false)
	private boolean active = true;

	@Column(name = "closed_note", length = 1000)
	private String closedNote;

	@Column(name = "closed_at")
	private Instant closedAt;

	@Embedded
	private Appeal appeal;

	private AccountAlert(UUID userId, AccountAlertKind kind, String reason, String message, UUID sentBy) {
		this.userId = DomainGuard.notNull(userId, "A pessoa");
		this.kind = DomainGuard.notNull(kind, "O tipo de alerta");
		this.reason = DomainGuard.maxLength(reason, 300, "O motivo");
		this.message = DomainGuard.notBlank(message, "A mensagem");
		this.sentBy = DomainGuard.notNull(sentBy, "Quem envia");
	}

	public static AccountAlert warning(UUID userId, String reason, String message, LocalDate deadline, UUID sentBy) {
		AccountAlert alert = new AccountAlert(userId, AccountAlertKind.WARNING, reason, message, sentBy);
		alert.deadline = DomainGuard.notNull(deadline, "O prazo para corrigir");
		return alert;
	}

	public static AccountAlert block(UUID userId, String reason, String message, UUID sentBy) {
		return new AccountAlert(userId, AccountAlertKind.BLOCK, reason, message, sentBy);
	}

	public void markSeen() {
		if (seenAt != null) {
			return;
		}
		this.seenAt = now();
	}

	public void submitAppeal(String text) {
		DomainGuard.require(active, "O alerta já está encerrado.");
		DomainGuard.require(appeal == null, "Já existe um recurso para este alerta.");
		this.appeal = Appeal.submit(text);
	}

	public void decideAppeal(boolean accepted, String answer, UUID reviewer) {
		DomainGuard.notNull(appeal, "O recurso");
		this.appeal = appeal.decide(accepted, answer, reviewer);
		closeWhenAppealAccepted(answer);
	}

	public void close(String note) {
		DomainGuard.require(active, "O alerta já está encerrado.");
		this.active = false;
		this.closedNote = DomainGuard.optionalMaxLength(note, 1000, "A nota de encerramento");
		this.closedAt = now();
	}

	private void closeWhenAppealAccepted(String answer) {
		if (!appeal.isAccepted()) {
			return;
		}
		close(answer);
	}

	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}

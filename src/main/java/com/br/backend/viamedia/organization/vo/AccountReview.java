package com.br.backend.viamedia.organization.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.organization.enums.AccountApproval;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Validação de uma conta pela Via Media: estado (pendente, aprovada ou recusada), nota da decisão e
 * quem decidiu e quando. Cada decisão produz uma nova instância imutável. Uma conta recusada pode corrigir os dados e
 * voltar a pendente para nova análise: a decisão anterior fica no histórico da auditoria.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record AccountReview(
		@Enumerated(EnumType.STRING) @Column(name = "approval", length = 10) AccountApproval status,
		@Column(name = "approval_note", length = 500) String note,
		@Column(name = "approved_by") UUID decidedBy,
		@Column(name = "approved_at") Instant decidedAt) {

	public AccountReview {
		DomainGuard.notNull(status, "O estado da validação");
		note = DomainGuard.optionalMaxLength(note, 500, "A nota da validação");
	}

	public static AccountReview pending() {
		return new AccountReview(AccountApproval.PENDING, null, null, null);
	}

	public static AccountReview preApproved() {
		return new AccountReview(AccountApproval.APPROVED, null, null, null);
	}

	public AccountReview approve(UUID reviewer) {
		return decide(AccountApproval.APPROVED, reviewer, null);
	}

	public AccountReview reject(UUID reviewer, String reason) {
		DomainGuard.notBlank(reason, "O motivo da recusa");
		return decide(AccountApproval.REJECTED, reviewer, reason);
	}

	public AccountReview resubmit() {
		DomainGuard.require(status == AccountApproval.REJECTED, "Só uma conta recusada pode pedir nova análise.");
		return new AccountReview(status.transitionTo(AccountApproval.PENDING), null, null, null);
	}

	public boolean isApproved() {
		return status == AccountApproval.APPROVED;
	}

	private AccountReview decide(AccountApproval decision, UUID reviewer, String reason) {
		DomainGuard.notNull(reviewer, "Quem valida");
		return new AccountReview(status.transitionTo(decision), reason, reviewer, Instant.now().truncatedTo(ChronoUnit.MICROS));
	}

}

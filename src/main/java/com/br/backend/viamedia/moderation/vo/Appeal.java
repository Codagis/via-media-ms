package com.br.backend.viamedia.moderation.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.moderation.enums.AppealStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

/**
 * Recurso de uma pessoa a um alerta ou bloqueio: o texto, quando foi submetido e a decisão da Via
 * Media (estado, resposta, quem decidiu e quando).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record Appeal(
		@Column(name = "appeal_text", length = 2000) String text,
		@Column(name = "appeal_submitted_at") Instant submittedAt,
		@Enumerated(EnumType.STRING) @Column(name = "appeal_status", length = 10) AppealStatus status,
		@Column(name = "appeal_answer", length = 2000) String answer,
		@Column(name = "appeal_decided_at") Instant decidedAt,
		@Column(name = "appeal_decided_by") UUID decidedBy) {

	private static final Map<Boolean, AppealStatus> OUTCOMES = Map.of(true, AppealStatus.ACCEPTED, false, AppealStatus.REJECTED);

	public Appeal {
		text = DomainGuard.maxLength(text, 2000, "O recurso");
		DomainGuard.notNull(submittedAt, "O instante do recurso");
		DomainGuard.notNull(status, "O estado do recurso");
		answer = DomainGuard.optionalMaxLength(answer, 2000, "A resposta");
	}

	public static Appeal submit(String text) {
		return new Appeal(text, now(), AppealStatus.PENDING, null, null, null);
	}

	public Appeal decide(boolean accepted, String answer, UUID reviewer) {
		DomainGuard.notNull(reviewer, "Quem decide");
		AppealStatus outcome = status.transitionTo(OUTCOMES.get(accepted));
		return new Appeal(text, submittedAt, outcome, DomainGuard.notBlank(answer, "A resposta"), now(), reviewer);
	}

	public boolean isAccepted() {
		return status == AppealStatus.ACCEPTED;
	}

	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}

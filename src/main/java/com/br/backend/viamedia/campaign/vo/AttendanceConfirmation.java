package com.br.backend.viamedia.campaign.vo;

import com.br.backend.viamedia.campaign.enums.ConfirmationAnswer;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Confirmação de presença na instalação (janela de 72, 48 e 24 horas): quando foi pedida, a resposta
 * do participante e quando foi enviado o último lembrete.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record AttendanceConfirmation(
		@Column(name = "confirmation_requested_at") Instant requestedAt,
		@Column(name = "confirmation_answered_at") Instant answeredAt,
		@Enumerated(EnumType.STRING) @Column(name = "confirmation_answer", length = 15) ConfirmationAnswer answer,
		@Column(name = "final_reminder_sent_at") Instant finalReminderSentAt) {

	public static AttendanceConfirmation requestedNow() {
		return new AttendanceConfirmation(now(), null, null, null);
	}

	public AttendanceConfirmation answered(ConfirmationAnswer answer) {
		return new AttendanceConfirmation(requestedAt, now(), answer, finalReminderSentAt);
	}

	public AttendanceConfirmation finalReminderSent() {
		return new AttendanceConfirmation(requestedAt, answeredAt, answer, now());
	}

	public boolean isAccepted() {
		return answer == ConfirmationAnswer.ACCEPTED;
	}

	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}

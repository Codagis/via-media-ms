package com.br.backend.viamedia.organization.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Reputação de uma conta numa escala de 0 a 100, ajustada por eventos como no-shows, desistências e
 * campanhas concluídas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record Reputation(@Column(name = "reputation") Short score) {

	public static final Reputation INITIAL = new Reputation((short) 100);

	private static final short MINIMUM = 0;

	private static final short MAXIMUM = 100;

	public Reputation {
		DomainGuard.notNull(score, "A reputação");
		DomainGuard.require(score >= MINIMUM && score <= MAXIMUM, "A reputação deve estar entre 0 e 100.");
	}

	public Reputation adjust(short delta) {
		int adjusted = Math.clamp(score + delta, MINIMUM, MAXIMUM);
		return new Reputation((short) adjusted);
	}

}

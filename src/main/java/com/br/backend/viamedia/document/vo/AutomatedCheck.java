package com.br.backend.viamedia.document.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Resultado da verificação automática de um documento por um fornecedor externo: pontuação de
 * confiança (0 a 100), sinais de risco detetados e instante da verificação.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record AutomatedCheck(
		@Column(name = "check_provider", length = 60) String provider,
		@Column(name = "check_score", precision = 5, scale = 2) BigDecimal score,
		@JdbcTypeCode(SqlTypes.ARRAY) @Column(name = "check_signals", columnDefinition = "text[]") String[] signals,
		@Column(name = "checked_at") Instant checkedAt) {

	private static final String[] NO_SIGNALS = new String[0];

	private static final BigDecimal MAXIMUM_SCORE = BigDecimal.valueOf(100);

	public AutomatedCheck {
		provider = DomainGuard.maxLength(provider, 60, "O fornecedor da verificação");
		DomainGuard.notNull(score, "A pontuação");
		DomainGuard.require(score.signum() >= 0 && score.compareTo(MAXIMUM_SCORE) <= 0, "A pontuação deve estar entre 0 e 100.");
		signals = Objects.requireNonNullElse(signals, NO_SIGNALS).clone();
		DomainGuard.notNull(checkedAt, "O instante da verificação");
	}

	public List<String> signalList() {
		return List.of(signals);
	}

	public boolean passes(BigDecimal threshold) {
		return signals.length == 0 && score.compareTo(threshold) >= 0;
	}

}

package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Montante monetário em euros com duas casas decimais e arredondamento bancário (HALF_EVEN). Nunca é
 * negativo: créditos e débitos são representados pelo sentido da operação, não pelo sinal.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record Money(@Column(name = "amount", precision = 12, scale = 2) BigDecimal amount) implements Comparable<Money> {

	public static final Money ZERO = new Money(BigDecimal.ZERO);

	private static final int SCALE = 2;

	public Money {
		amount = DomainGuard.notNull(amount, "O montante").setScale(SCALE, RoundingMode.HALF_EVEN);
		DomainGuard.require(amount.signum() >= 0, "O montante não pode ser negativo.");
	}

	public static Money euros(String amount) {
		return new Money(new BigDecimal(amount));
	}

	public static Money euros(BigDecimal amount) {
		return new Money(amount);
	}

	public Money plus(Money other) {
		return new Money(amount.add(other.amount));
	}

	public Money minus(Money other) {
		return new Money(amount.subtract(other.amount));
	}

	public Money times(int quantity) {
		return new Money(amount.multiply(BigDecimal.valueOf(quantity)));
	}

	public Money times(BigDecimal factor) {
		return new Money(amount.multiply(factor));
	}

	public boolean isZero() {
		return amount.signum() == 0;
	}

	@Override
	public int compareTo(Money other) {
		return amount.compareTo(other.amount);
	}

}

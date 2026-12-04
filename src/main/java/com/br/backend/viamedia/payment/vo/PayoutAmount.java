package com.br.backend.viamedia.payment.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.Money;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

import java.math.BigDecimal;

/**
 * Valores de um recibo: montante base, taxa e valor de IVA e retenção na fonte. O líquido a transferir
 * é o montante com IVA menos a retenção.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record PayoutAmount(
		@Embedded
		@AttributeOverride(name = "amount", column = @Column(name = "amount", precision = 12, scale = 2))
		Money base,
		@Column(name = "vat_rate", precision = 5, scale = 4) BigDecimal vatRate,
		@Embedded
		@AttributeOverride(name = "amount", column = @Column(name = "vat_amount", precision = 12, scale = 2))
		Money vat,
		@Embedded
		@AttributeOverride(name = "amount", column = @Column(name = "withholding_amount", precision = 12, scale = 2))
		Money withholding) {

	public PayoutAmount {
		DomainGuard.notNull(base, "O montante");
		DomainGuard.notNull(vatRate, "A taxa de IVA");
		DomainGuard.require(vatRate.signum() >= 0 && vatRate.compareTo(BigDecimal.ONE) <= 0, "A taxa de IVA deve estar entre 0 e 1.");
		DomainGuard.notNull(vat, "O IVA");
		DomainGuard.notNull(withholding, "A retenção");
	}

	public static PayoutAmount of(Money base, BigDecimal vatRate, Money withholding) {
		return new PayoutAmount(base, vatRate, base.times(vatRate), withholding);
	}

	public static PayoutAmount exempt(Money base) {
		return new PayoutAmount(base, BigDecimal.ZERO, Money.ZERO, Money.ZERO);
	}

	public Money net() {
		return base.plus(vat).minus(withholding);
	}

}

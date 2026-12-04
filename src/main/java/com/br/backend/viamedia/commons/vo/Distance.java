package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Distância percorrida em quilómetros, com duas casas decimais. Usada na quilometragem diária, por
 * concelho e total dos veículos em campanha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record Distance(@Column(name = "km", precision = 12, scale = 2) BigDecimal kilometers) {

	public static final Distance ZERO = new Distance(BigDecimal.ZERO);

	private static final int SCALE = 2;

	public Distance {
		kilometers = DomainGuard.notNull(kilometers, "A distância").setScale(SCALE, RoundingMode.HALF_EVEN);
		DomainGuard.require(kilometers.signum() >= 0, "A distância não pode ser negativa.");
	}

	public static Distance kilometers(String value) {
		return new Distance(new BigDecimal(value));
	}

	public Distance plus(Distance other) {
		return new Distance(kilometers.add(other.kilometers));
	}

}

package com.br.backend.viamedia.fleet.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Especificação de um veículo segundo o certificado de matrícula: marca, modelo, ano de fabrico e tipo
 * de carroçaria.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record VehicleSpecification(
		@Column(name = "brand", length = 60) String brand,
		@Column(name = "model", length = 80) String model,
		@Column(name = "manufacture_year") Short manufactureYear,
		@Column(name = "body_type", length = 40) String bodyType) {

	private static final int OLDEST_YEAR = 1950;

	private static final int NEWEST_YEAR = 2100;

	public VehicleSpecification {
		brand = DomainGuard.maxLength(brand, 60, "A marca");
		model = DomainGuard.maxLength(model, 80, "O modelo");
		DomainGuard.notNull(manufactureYear, "O ano de fabrico");
		DomainGuard.require(manufactureYear >= OLDEST_YEAR && manufactureYear <= NEWEST_YEAR, "O ano de fabrico é inválido.");
		bodyType = DomainGuard.maxLength(bodyType, 40, "O tipo de carroçaria");
	}

	public String label() {
		return brand + " " + model;
	}

}

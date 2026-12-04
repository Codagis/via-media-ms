package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.regex.Pattern;

/**
 * Morada postal portuguesa: rua, código postal no formato {@code 0000-000}, distrito e concelho.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record PostalAddress(
		@Column(name = "address", length = 300) String street,
		@Column(name = "postal_code", length = 8) String postalCode,
		@Column(name = "district", length = 60) String district,
		@Column(name = "municipality", length = 80) String municipality) {

	private static final Pattern POSTAL_CODE_FORMAT = Pattern.compile("^[0-9]{4}-[0-9]{3}$");

	public PostalAddress {
		street = DomainGuard.maxLength(street, 300, "A morada");
		postalCode = DomainGuard.matches(postalCode, POSTAL_CODE_FORMAT, "O código postal");
		district = DomainGuard.maxLength(district, Locality.MAXIMUM_DISTRICT_LENGTH, "O distrito");
		municipality = DomainGuard.maxLength(municipality, Locality.MAXIMUM_MUNICIPALITY_LENGTH, "O concelho");
	}

	public Locality locality() {
		return Locality.of(district, municipality);
	}

}

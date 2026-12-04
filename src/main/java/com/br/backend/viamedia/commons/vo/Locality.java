package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Localidade administrativa portuguesa: distrito e concelho. Base da segmentação geográfica das
 * campanhas e das licenças municipais de publicidade.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record Locality(
		@Column(name = "district", length = 60) String district,
		@Column(name = "municipality", length = 80) String municipality) {

	public static final int MAXIMUM_DISTRICT_LENGTH = 60;

	public static final int MAXIMUM_MUNICIPALITY_LENGTH = 80;

	public Locality {
		district = DomainGuard.maxLength(district, MAXIMUM_DISTRICT_LENGTH, "O distrito");
		municipality = DomainGuard.maxLength(municipality, MAXIMUM_MUNICIPALITY_LENGTH, "O concelho");
	}

	public static Locality of(String district, String municipality) {
		return new Locality(district, municipality);
	}

}

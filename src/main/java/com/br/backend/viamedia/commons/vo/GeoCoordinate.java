package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Coordenada geográfica WGS 84 (latitude e longitude em graus decimais), usada no GPS dos veículos e
 * na localização das fotografias.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record GeoCoordinate(
		@Column(name = "latitude") Double latitude,
		@Column(name = "longitude") Double longitude) {

	private static final double MAXIMUM_LATITUDE = 90;

	private static final double MAXIMUM_LONGITUDE = 180;

	public GeoCoordinate {
		DomainGuard.notNull(latitude, "A latitude");
		DomainGuard.notNull(longitude, "A longitude");
		DomainGuard.require(Math.abs(latitude) <= MAXIMUM_LATITUDE, "A latitude está fora do intervalo.");
		DomainGuard.require(Math.abs(longitude) <= MAXIMUM_LONGITUDE, "A longitude está fora do intervalo.");
	}

	public static GeoCoordinate of(double latitude, double longitude) {
		return new GeoCoordinate(latitude, longitude);
	}

}

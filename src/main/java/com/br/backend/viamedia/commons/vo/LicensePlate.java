package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Matrícula portuguesa no formato {@code XX-XX-XX}. Aceita a matrícula com ou sem hífenes e guarda-a
 * sempre normalizada, em maiúsculas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record LicensePlate(@Column(name = "plate", length = 8) String value) {

	private static final Pattern COMPACT_FORMAT = Pattern.compile("^[A-Z0-9]{6}$");

	public LicensePlate {
		String compact = DomainGuard.notBlank(value, "A matrícula").replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
		DomainGuard.matches(compact, COMPACT_FORMAT, "A matrícula");
		value = String.join("-", compact.substring(0, 2), compact.substring(2, 4), compact.substring(4, 6));
	}

	public static LicensePlate of(String value) {
		return new LicensePlate(value);
	}

}

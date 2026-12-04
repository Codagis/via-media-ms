package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Cor em hexadecimal no formato {@code #RRGGBB}, usada nas cores de marca das campanhas e no white
 * label das empresas de publicidade.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record HexColor(@Column(name = "color", length = 7) String value) {

	private static final Pattern FORMAT = Pattern.compile("^#[0-9A-F]{6}$");

	public HexColor {
		value = DomainGuard.notBlank(value, "A cor").toUpperCase(Locale.ROOT);
		DomainGuard.matches(value, FORMAT, "A cor");
	}

	public static HexColor of(String value) {
		return new HexColor(value);
	}

}

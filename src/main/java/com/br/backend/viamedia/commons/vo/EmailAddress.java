package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Endereço de e-mail normalizado em minúsculas e validado no formato. Garante que a unicidade por
 * e-mail não depende de maiúsculas e que nenhum endereço malformado chega à base de dados.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record EmailAddress(@Column(name = "email", length = 254) String value) {

	public static final int MAXIMUM_LENGTH = 254;

	private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

	public EmailAddress {
		value = DomainGuard.maxLength(value, MAXIMUM_LENGTH, "O e-mail").toLowerCase(Locale.ROOT);
		DomainGuard.matches(value, FORMAT, "O e-mail");
	}

	public static EmailAddress of(String value) {
		return new EmailAddress(value);
	}

}

package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.regex.Pattern;

/**
 * Número de telefone em formato internacional simplificado (dígitos com prefixo opcional), sem espaços
 * nem separadores, pronto para envio de SMS e para contacto.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record PhoneNumber(@Column(name = "phone", length = 20) String value) {

	private static final Pattern FORMAT = Pattern.compile("^\\+?[0-9]{9,15}$");

	private static final Pattern SEPARATORS = Pattern.compile("[\\s().-]");

	public PhoneNumber {
		value = SEPARATORS.matcher(DomainGuard.notBlank(value, "O telefone")).replaceAll("");
		DomainGuard.matches(value, FORMAT, "O telefone");
	}

	public static PhoneNumber of(String value) {
		return new PhoneNumber(value);
	}

}

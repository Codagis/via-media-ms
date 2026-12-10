package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.regex.Pattern;

/**
 * Número de Identificação Fiscal português (NIF/NIPC) com nove dígitos e dígito de controlo validado
 * pelo algoritmo módulo 11 da Autoridade Tributária. Um NIF de pessoa singular começa por 1, 2 ou 3.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record TaxNumber(@Column(name = "nif", length = 9) String value) {

	private static final Pattern FORMAT = Pattern.compile("^[0-9]{9}$");

	private static final int MODULUS = 11;

	private static final String PERSON_PREFIXES = "123";

	public TaxNumber {
		value = DomainGuard.matches(value, FORMAT, "O NIF");
		DomainGuard.require(hasValidCheckDigit(value), "O NIF não é válido.");
	}

	public static TaxNumber of(String value) {
		return new TaxNumber(value);
	}

	public boolean isPerson() {
		return PERSON_PREFIXES.indexOf(value.charAt(0)) >= 0;
	}

	private static boolean hasValidCheckDigit(String digits) {
		int sum = 0;
		for (int position = 0; position < 8; position++) {
			sum += Character.getNumericValue(digits.charAt(position)) * (9 - position);
		}
		int expected = (MODULUS - sum % MODULUS) % MODULUS % 10;
		return expected == Character.getNumericValue(digits.charAt(8));
	}

}

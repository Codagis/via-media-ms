package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigInteger;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * International Bank Account Number normalizado (maiúsculas, sem espaços) e validado pela estrutura e
 * pelos dígitos de controlo ISO 13616 (módulo 97). Usado nas transferências SEPA da plataforma.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record Iban(@Column(name = "iban", length = 34) String value) {

	private static final Pattern FORMAT = Pattern.compile("^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$");

	private static final BigInteger MODULUS = BigInteger.valueOf(97);

	private static final int VISIBLE_DIGITS = 4;

	public Iban {
		value = DomainGuard.notBlank(value, "O IBAN").replace(" ", "").toUpperCase(Locale.ROOT);
		DomainGuard.matches(value, FORMAT, "O IBAN");
		DomainGuard.require(hasValidChecksum(value), "O IBAN não é válido.");
	}

	public static Iban of(String value) {
		return new Iban(value);
	}

	public String countryCode() {
		return value.substring(0, 2);
	}

	public String masked() {
		return countryCode() + "•••• " + value.substring(value.length() - VISIBLE_DIGITS);
	}

	private static boolean hasValidChecksum(String iban) {
		String rearranged = iban.substring(4) + iban.substring(0, 4);
		StringBuilder numeric = new StringBuilder();
		rearranged.chars().forEach(character -> numeric.append(Character.getNumericValue(character)));
		return new BigInteger(numeric.toString()).mod(MODULUS).intValue() == 1;
	}

}

package com.br.backend.viamedia.commons.validation;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;

import java.util.regex.Pattern;

/**
 * Verificações reutilizáveis das regras de domínio. Centraliza as guardas usadas pelas entidades e
 * pelos value objects, lançando {@link DomainRuleViolationException} quando uma regra não se cumpre.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public final class DomainGuard {

	private DomainGuard() {
	}

	public static void require(boolean condition, String message) {
		if (condition) {
			return;
		}
		throw new DomainRuleViolationException(message);
	}

	public static <T> T notNull(T value, String field) {
		require(value != null, field + " é obrigatório.");
		return value;
	}

	public static String notBlank(String value, String field) {
		require(value != null && !value.isBlank(), field + " é obrigatório.");
		return value.strip();
	}

	public static String maxLength(String value, int maximum, String field) {
		String text = notBlank(value, field);
		require(text.length() <= maximum, field + " excede " + maximum + " caracteres.");
		return text;
	}

	public static String optionalMaxLength(String value, int maximum, String field) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return maxLength(value, maximum, field);
	}

	public static String matches(String value, Pattern pattern, String field) {
		String text = notBlank(value, field);
		require(pattern.matcher(text).matches(), field + " tem um formato inválido.");
		return text;
	}

	public static int positive(int value, String field) {
		require(value > 0, field + " deve ser maior que zero.");
		return value;
	}

	public static int notNegative(int value, String field) {
		require(value >= 0, field + " não pode ser negativo.");
		return value;
	}

}

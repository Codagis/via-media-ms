package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Resumo SHA-256 em hexadecimal minúsculo (64 caracteres), usado para provar a integridade de
 * ficheiros, fotografias, contratos e da cadeia de auditoria.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record Sha256Digest(@Column(name = "sha256", length = 64) String value) {

	private static final Pattern FORMAT = Pattern.compile("^[0-9a-f]{64}$");

	public Sha256Digest {
		value = DomainGuard.notBlank(value, "O hash SHA-256").toLowerCase(Locale.ROOT);
		DomainGuard.matches(value, FORMAT, "O hash SHA-256");
	}

	public static Sha256Digest of(String value) {
		return new Sha256Digest(value);
	}

}

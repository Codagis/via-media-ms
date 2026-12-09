package com.br.backend.viamedia.security.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

/**
 * Verificação anti-bot (Cloudflare Turnstile) no cadastro público. Desligada por omissão; ligada, exige a chave
 * secreta e confirma cada token no endereço de verificação da Cloudflare.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Validated
@ConfigurationProperties("via-media.bot-protection")
public record BotProtectionProperties(
		boolean enabled,
		String secretKey,
		@NotNull URI verifyUri) {

	@AssertTrue(message = "A verificação anti-bot ligada precisa da chave secreta (TURNSTILE_SECRET_KEY).")
	public boolean isSecretPresentWhenEnabled() {
		return !enabled || (secretKey != null && !secretKey.isBlank());
	}

}

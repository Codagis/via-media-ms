package com.br.backend.viamedia.identity.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Versões em vigor dos termos de uso e da política de privacidade. São as versões gravadas quando alguém os
 * aceita no cadastro; ao publicar uma nova versão dos textos, a versão aqui muda também.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Validated
@ConfigurationProperties("via-media.legal")
public record LegalProperties(
		@NotBlank @Size(max = 20) String termsVersion,
		@NotBlank @Size(max = 20) String privacyVersion) {
}

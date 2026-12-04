package com.br.backend.viamedia.identity.config;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Dados do primeiro arranque: a conta da plataforma e a pessoa que a administra. Só são usados enquanto
 * não existir nenhum administrador da plataforma.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Validated
@ConfigurationProperties("via-media.bootstrap")
public record BootstrapProperties(
		boolean enabled,
		@NotBlank String organizationName,
		@NotBlank String organizationTaxNumber,
		@NotBlank @Email String organizationEmail,
		@NotBlank String adminName,
		@NotBlank @Email String adminEmail) {

}

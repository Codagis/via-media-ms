package com.br.backend.viamedia.security.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Ligação à Admin API do Keycloak com a conta de serviço da API (client credentials): endereço interno,
 * realm, credenciais do cliente e o cliente web para onde apontam os e-mails de ativação.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Validated
@ConfigurationProperties("via-media.keycloak")
public record KeycloakProperties(
		@NotBlank String baseUrl,
		@NotBlank String realm,
		@NotBlank String clientId,
		@NotBlank String clientSecret,
		@NotBlank String webClientId,
		@NotBlank String webRedirectUri,
		@NotNull Duration actionEmailLifespan,
		@NotNull Duration connectTimeout,
		@NotNull Duration readTimeout) {

	public String realmUrl() {
		return baseUrl + "/realms/" + realm;
	}

	public String adminRealmUrl() {
		return baseUrl + "/admin/realms/" + realm;
	}

}

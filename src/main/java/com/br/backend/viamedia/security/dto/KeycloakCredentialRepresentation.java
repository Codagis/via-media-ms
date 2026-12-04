package com.br.backend.viamedia.security.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Credencial de uma pessoa no Keycloak (palavra-passe, TOTP, WebAuthn): só os metadados, nunca o segredo.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KeycloakCredentialRepresentation(String id, String type, Long createdDate, String userLabel) {

	public static final String ONE_TIME_PASSWORD = "otp";

	public boolean isOneTimePassword() {
		return ONE_TIME_PASSWORD.equals(type);
	}

}

package com.br.backend.viamedia.security.dto;

import com.br.backend.viamedia.security.enums.KeycloakRequiredAction;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Optional;

/**
 * Pessoa na Admin API do Keycloak. Os campos a null não são enviados, por isso a mesma representação serve para criar e para alterar só o que muda.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public record KeycloakUserRepresentation(String id, String username, String email, String firstName, String lastName, Boolean enabled,
		Boolean emailVerified, List<String> requiredActions) {

	public static KeycloakUserRepresentation newUser(String email, String name, List<KeycloakRequiredAction> requiredActions) {
		return new KeycloakUserRepresentation(null, email, email, name, null, true, false,
				requiredActions.stream().map(Enum::name).toList());
	}

	public static KeycloakUserRepresentation named(String name) {
		return new KeycloakUserRepresentation(null, null, null, name, null, null, null, null);
	}

	public static KeycloakUserRepresentation enabled(boolean enabled) {
		return new KeycloakUserRepresentation(null, null, null, null, null, enabled, null, null);
	}

	public static KeycloakUserRepresentation requiredActions(List<String> requiredActions) {
		return new KeycloakUserRepresentation(null, null, null, null, null, null, null, List.copyOf(requiredActions));
	}

	public List<String> pendingActions() {
		return Optional.ofNullable(requiredActions).orElse(List.of());
	}

}

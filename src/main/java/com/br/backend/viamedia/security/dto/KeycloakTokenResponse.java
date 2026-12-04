package com.br.backend.viamedia.security.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Resposta do endpoint de token do Keycloak ao pedido client credentials da conta de serviço.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KeycloakTokenResponse(@JsonProperty("access_token") String accessToken, @JsonProperty("expires_in") long expiresIn) {

}

package com.br.backend.viamedia.security.keycloak;

import java.io.Serial;

/**
 * Falha ao comunicar com o Keycloak (indisponível, credenciais da conta de serviço inválidas ou resposta inesperada). A API responde 502 sem expor o detalhe.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public class KeycloakIntegrationException extends RuntimeException {

	@Serial
	private static final long serialVersionUID = 1L;

	public KeycloakIntegrationException(String message) {
		super(message);
	}

	public KeycloakIntegrationException(String message, Throwable cause) {
		super(message, cause);
	}

}

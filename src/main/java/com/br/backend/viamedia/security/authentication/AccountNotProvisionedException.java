package com.br.backend.viamedia.security.authentication;

import org.springframework.security.core.AuthenticationException;

import java.io.Serial;

/**
 * O token é válido mas não corresponde a nenhuma pessoa registada na Via Media (identidade criada no
 * Keycloak fora da API, ou pessoa removida). O pedido é recusado com 401.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public class AccountNotProvisionedException extends AuthenticationException {

	@Serial
	private static final long serialVersionUID = 1L;

	public AccountNotProvisionedException() {
		super("A identidade não está associada a nenhuma conta da Via Media.");
	}

}

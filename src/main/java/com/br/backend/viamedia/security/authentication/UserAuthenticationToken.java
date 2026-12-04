package com.br.backend.viamedia.security.authentication;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.io.Serial;
import java.util.Collection;

/**
 * Autenticação de um pedido com token do Keycloak já validado. O principal é a pessoa da Via Media e o
 * nome é o id dela, o que permite à auditoria atribuir cada alteração à pessoa certa.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public class UserAuthenticationToken extends AbstractAuthenticationToken {

	@Serial
	private static final long serialVersionUID = 1L;

	private final AuthenticatedUser user;

	private final transient Jwt token;

	public UserAuthenticationToken(AuthenticatedUser user, Jwt token, Collection<? extends GrantedAuthority> authorities) {
		super(authorities);
		this.user = user;
		this.token = token;
		setAuthenticated(true);
	}

	@Override
	public AuthenticatedUser getPrincipal() {
		return user;
	}

	@Override
	public Jwt getCredentials() {
		return token;
	}

	@Override
	public String getName() {
		return user.id().toString();
	}

}

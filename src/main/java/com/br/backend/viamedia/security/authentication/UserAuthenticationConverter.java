package com.br.backend.viamedia.security.authentication;

import com.br.backend.viamedia.identity.dto.AuthenticatedUserDto;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.identity.service.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Converte um token validado na pessoa autenticada. A cada pedido lê a conta pelo {@code sub} (índice
 * único): os níveis de acesso e o estado vêm sempre da base de dados, por isso uma suspensão ou uma
 * mudança de permissões vale de imediato, sem esperar que o token expire. Uma conta suspensa é recusada com o motivo
 * da suspensão. Quando a pessoa muda o e-mail no Keycloak (com a confirmação no novo endereço), o primeiro token com o
 * novo e-mail confirmado atualiza também a conta da Via Media.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Component
@RequiredArgsConstructor
public class UserAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

	public static final String MFA_VERIFIED_AUTHORITY = "MFA_VERIFIED";

	private static final String ROLE_PREFIX = "ROLE_";

	private static final String EMAIL_CLAIM = "email";

	private static final String EMAIL_VERIFIED_CLAIM = "email_verified";

	private final UserRepository users;

	private final ProfileService profiles;

	@Override
	public AbstractAuthenticationToken convert(Jwt jwt) {
		AuthenticatedUserDto account = users.findAuthenticatedBySubject(jwt.getSubject()).orElseThrow(AccountNotProvisionedException::new);
		if (!account.getStatus().isSignInAllowed()) {
			throw new AccountSuspendedException(account.getStatusReason());
		}
		confirmedEmail(jwt).filter(email -> !email.equalsIgnoreCase(account.getEmail())).ifPresent(email -> {
			profiles.adoptConfirmedEmail(account.getId(), email);
			account.setEmail(email);
		});
		AuthenticatedUser user = AuthenticatedUser.from(account, jwt);
		return new UserAuthenticationToken(user, jwt, authorities(user));
	}

	private static Optional<String> confirmedEmail(Jwt jwt) {
		return Optional.ofNullable(jwt.getClaimAsString(EMAIL_CLAIM)).filter(email -> Boolean.TRUE.equals(jwt.getClaimAsBoolean(EMAIL_VERIFIED_CLAIM)));
	}

	private static List<GrantedAuthority> authorities(AuthenticatedUser user) {
		Stream<String> roles = user.roles().stream().map(role -> ROLE_PREFIX + role.name());
		Stream<String> factors = Stream.of(MFA_VERIFIED_AUTHORITY).filter(factor -> user.mfaVerified());
		return Stream.concat(roles, factors).<GrantedAuthority>map(SimpleGrantedAuthority::new).toList();
	}

}

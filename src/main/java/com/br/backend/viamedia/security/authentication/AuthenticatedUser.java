package com.br.backend.viamedia.security.authentication;

import com.br.backend.viamedia.identity.dto.AuthenticatedUserDto;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.enums.UserStatus;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Pessoa autenticada no pedido em curso: junta a conta da Via Media (lida da base de dados, que é a
 * fonte de verdade dos níveis de acesso e do estado) com o que o token prova sobre o login (métodos de
 * autenticação usados e quando aconteceu).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public record AuthenticatedUser(
		UUID id,
		UUID organizationId,
		String subject,
		String email,
		UserStatus status,
		Set<UserRole> roles,
		boolean mfaEnabled,
		Set<String> authenticationMethods,
		Instant authenticatedAt) {

	public static final String ONE_TIME_PASSWORD_METHOD = "otp";

	private static final String AUTHENTICATION_METHODS_CLAIM = "amr";

	private static final String AUTHENTICATION_TIME_CLAIM = "auth_time";

	public AuthenticatedUser {
		roles = Set.copyOf(roles);
		authenticationMethods = Set.copyOf(authenticationMethods);
	}

	public static AuthenticatedUser from(AuthenticatedUserDto account, Jwt jwt) {
		List<String> methods = Optional.ofNullable(jwt.getClaimAsStringList(AUTHENTICATION_METHODS_CLAIM)).orElse(List.of());
		return new AuthenticatedUser(account.getId(), account.getOrganizationId(), account.getSubject(), account.getEmail(), account.getStatus(),
				Set.copyOf(account.getRoles()), account.isMfaEnabled(), Set.copyOf(methods), jwt.getClaimAsInstant(AUTHENTICATION_TIME_CLAIM));
	}

	public boolean isPlatformStaff() {
		return roles.stream().anyMatch(UserRole::isPlatformStaff);
	}

	public boolean mfaRequired() {
		return mfaEnabled || isPlatformStaff();
	}

	public boolean mfaVerified() {
		return authenticationMethods.contains(ONE_TIME_PASSWORD_METHOD);
	}

	public boolean authenticatedWithin(Duration maximumAge) {
		return Optional.ofNullable(authenticatedAt).filter(moment -> moment.isAfter(Instant.now().minus(maximumAge))).isPresent();
	}

}

package com.br.backend.viamedia.security.jwt;

import com.br.backend.viamedia.security.config.SecurityProperties;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Regras que um token de acesso do Keycloak tem de cumprir para entrar na API: assinatura já validada
 * pelo decoder (só RS256), dentro da validade, emitido pelo realm certo, destinado a esta API, do tipo
 * {@code Bearer} (recusa id tokens e refresh tokens) e pedido por um cliente autorizado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public final class AccessTokenValidators {

	private static final String TOKEN_TYPE_CLAIM = "typ";

	private static final String AUTHORIZED_PARTY_CLAIM = "azp";

	private static final String ACCESS_TOKEN_TYPE = "Bearer";

	private AccessTokenValidators() {
	}

	public static OAuth2TokenValidator<Jwt> create(SecurityProperties properties) {
		return new DelegatingOAuth2TokenValidator<>(List.of(
				new JwtTimestampValidator(properties.clockSkew()),
				new JwtIssuerValidator(properties.issuerUri()),
				audience(properties.audience()),
				new JwtClaimValidator<String>(TOKEN_TYPE_CLAIM, ACCESS_TOKEN_TYPE::equals),
				new JwtClaimValidator<String>(AUTHORIZED_PARTY_CLAIM, properties.authorizedClients()::contains),
				new JwtClaimValidator<String>(JwtClaimNames.SUB, Objects::nonNull),
				new JwtClaimValidator<Object>(JwtClaimNames.EXP, Objects::nonNull)));
	}

	private static OAuth2TokenValidator<Jwt> audience(String expected) {
		OAuth2Error error = new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "O token não se destina a esta API.", null);
		Predicate<Jwt> destinedToApi = jwt -> Optional.ofNullable(jwt.getAudience()).orElse(List.of()).contains(expected);
		return jwt -> Optional.of(jwt).filter(destinedToApi).map(valid -> OAuth2TokenValidatorResult.success()).orElse(OAuth2TokenValidatorResult.failure(error));
	}

}

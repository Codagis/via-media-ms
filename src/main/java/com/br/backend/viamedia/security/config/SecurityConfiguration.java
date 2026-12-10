package com.br.backend.viamedia.security.config;

import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.security.authentication.UserAuthenticationConverter;
import com.br.backend.viamedia.security.authorization.AccountAccessAuthorizationManager;
import com.br.backend.viamedia.security.jwt.AccessTokenValidators;
import com.br.backend.viamedia.security.web.ProblemAccessDeniedHandler;
import com.br.backend.viamedia.security.web.ProblemAuthenticationEntryPoint;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.net.URI;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;

/**
 * Segurança HTTP da API como servidor de recursos OAuth 2.0 do Keycloak:
 * <ul>
 * <li>só tokens Bearer (JWT RS256) validados pela {@link AccessTokenValidators}; sem sessões, cookies,
 * formulários nem autenticação básica, por isso o CSRF não se aplica;</li>
 * <li>a pessoa e os níveis de acesso vêm da base de dados a cada pedido;</li>
 * <li>sem sessão, só o cadastro público de empresas e do motorista independente e o funil do cadastro, com limite de
 * pedidos por IP ({@link com.br.backend.viamedia.security.web.PublicRateLimitFilter}), e as listas de referência
 * (planos, distritos e concelhos, indicativos de telefone, marcas e modelos de carro aceites, tipos de
 * carroçaria);</li>
 * <li>sem sessão, também abrir e aceitar um link de convite ou de ativação de conta: o token do link é a prova do
 * convite;</li>
 * <li>segundo fator obrigatório para a equipa da Via Media e para quem o ativou;</li>
 * <li>cabeçalhos de segurança restritivos (HSTS, CSP, sem frames, sem referrer, sem cache).</li>
 * </ul>
 * A documentação OpenAPI tem uma cadeia própria, ativa só quando o springdoc está ligado (desenvolvimento).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties({ SecurityProperties.class, KeycloakProperties.class, RateLimitProperties.class, BotProtectionProperties.class })
public class SecurityConfiguration {

	private static final String API_CONTENT_SECURITY_POLICY = "default-src 'none'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'";

	private static final String DOCS_CONTENT_SECURITY_POLICY = "default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; "
			+ "img-src 'self' data:; connect-src 'self' %s; frame-ancestors 'none'; base-uri 'self'; form-action 'self'";

	private static final String PERMISSIONS_POLICY = "accelerometer=(), camera=(), geolocation=(), gyroscope=(), microphone=(), payment=(), usb=()";

	private static final String[] DOCUMENTATION = { "/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**" };

	private static final String[] PUBLIC_SIGNUP = { "/api/v1/signup", "/api/v1/signup/independent", "/api/v1/signup/track" };

	private static final String[] PUBLIC_REFERENCE_DATA = { "/api/v1/plans", "/api/v1/locations", "/api/v1/phone-codes", "/api/v1/vehicle-catalog",
			"/api/v1/vehicle-catalog/body-types" };

	private static final String[] PUBLIC_INVITATIONS = { "/api/v1/invitations/*", "/api/v1/account-invites/*" };

	private static final String[] PUBLIC_INVITATION_ACCEPTANCE = { "/api/v1/invitations/*/accept", "/api/v1/account-invites/*/accept" };

	private static final String[] HEALTH_PROBES = { "/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness" };

	@Bean
	@Order(1)
	SecurityFilterChain documentationSecurityFilterChain(HttpSecurity http, SecurityProperties properties) throws Exception {
		http.securityMatcher(DOCUMENTATION)
				.authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
				.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.headers(headers -> headers
						.contentSecurityPolicy(csp -> csp.policyDirectives(DOCS_CONTENT_SECURITY_POLICY.formatted(issuerOrigin(properties))))
						.frameOptions(frame -> frame.deny()));
		return http.build();
	}

	@Bean
	@Order(2)
	SecurityFilterChain apiSecurityFilterChain(HttpSecurity http, JwtDecoder jwtDecoder, UserAuthenticationConverter authenticationConverter,
			AccountAccessAuthorizationManager accountAccess, ProblemAuthenticationEntryPoint entryPoint, ProblemAccessDeniedHandler accessDeniedHandler)
			throws Exception {
		http.csrf(AbstractHttpConfigurer::disable)
				.cors(cors -> {
				})
				.formLogin(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.logout(AbstractHttpConfigurer::disable)
				.requestCache(AbstractHttpConfigurer::disable)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(requests -> requests
						.requestMatchers(HttpMethod.GET, HEALTH_PROBES).permitAll()
						.requestMatchers("/error").permitAll()
						.requestMatchers(HttpMethod.OPTIONS, "/api/**").permitAll()
						.requestMatchers(HttpMethod.POST, PUBLIC_SIGNUP).permitAll()
						.requestMatchers(HttpMethod.GET, PUBLIC_REFERENCE_DATA).permitAll()
						.requestMatchers(HttpMethod.GET, PUBLIC_INVITATIONS).permitAll()
						.requestMatchers(HttpMethod.POST, PUBLIC_INVITATION_ACCEPTANCE).permitAll()
						.requestMatchers("/actuator/**").access(platformStaff(accountAccess, UserRole.PLATFORM_ADMIN))
						.requestMatchers("/api/v1/admin/**").access(platformStaff(accountAccess, UserRole.PLATFORM_ADMIN, UserRole.PLATFORM_OPS))
						.anyRequest().access(accountAccess))
				.oauth2ResourceServer(resourceServer -> resourceServer
						.jwt(jwt -> jwt.decoder(jwtDecoder).jwtAuthenticationConverter(authenticationConverter))
						.authenticationEntryPoint(entryPoint)
						.accessDeniedHandler(accessDeniedHandler))
				.exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(entryPoint).accessDeniedHandler(accessDeniedHandler))
				.headers(headers -> headers
						.contentSecurityPolicy(csp -> csp.policyDirectives(API_CONTENT_SECURITY_POLICY))
						.frameOptions(frame -> frame.deny())
						.referrerPolicy(referrer -> referrer.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
						.httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(Duration.ofDays(365).toSeconds()))
						.addHeaderWriter(new StaticHeadersWriter("Permissions-Policy", PERMISSIONS_POLICY))
						.addHeaderWriter(new StaticHeadersWriter("Cross-Origin-Opener-Policy", "same-origin"))
						.addHeaderWriter(new StaticHeadersWriter("Cross-Origin-Resource-Policy", "same-origin")));
		return http.build();
	}

	@Bean
	JwtDecoder jwtDecoder(SecurityProperties properties) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri())
				.jwsAlgorithm(SignatureAlgorithm.RS256)
				.build();
		decoder.setJwtValidator(AccessTokenValidators.create(properties));
		return decoder;
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(SecurityProperties properties) {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(properties.allowedOrigins());
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, "X-Request-Id"));
		configuration.setExposedHeaders(List.of(HttpHeaders.WWW_AUTHENTICATE, HttpHeaders.LOCATION, "X-Request-Id"));
		configuration.setAllowCredentials(false);
		configuration.setMaxAge(Duration.ofHours(1));
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", configuration);
		return source;
	}

	private static AuthorizationManager<RequestAuthorizationContext> platformStaff(
			AccountAccessAuthorizationManager accountAccess, UserRole... roles) {
		String[] names = Arrays.stream(roles).map(Enum::name).toArray(String[]::new);
		return AuthorizationManagers.allOf(accountAccess, AuthorityAuthorizationManager.hasAnyRole(names));
	}

	private static String issuerOrigin(SecurityProperties properties) {
		URI issuer = URI.create(properties.issuerUri());
		return issuer.getScheme() + "://" + issuer.getAuthority();
	}

}

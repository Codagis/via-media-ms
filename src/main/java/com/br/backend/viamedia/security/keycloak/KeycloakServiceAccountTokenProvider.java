package com.br.backend.viamedia.security.keycloak;

import com.br.backend.viamedia.security.config.KeycloakProperties;
import com.br.backend.viamedia.security.dto.KeycloakTokenResponse;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Obtém e guarda em memória o token da conta de serviço da API (client credentials, autenticação do
 * cliente por HTTP Basic). O token é renovado pouco antes de expirar e descartado quando o Keycloak o
 * recusa; o segredo nunca é registado em log.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Component
public class KeycloakServiceAccountTokenProvider {

	private static final Duration RENEWAL_MARGIN = Duration.ofSeconds(30);

	private final RestClient client;

	private final KeycloakProperties properties;

	private final ReentrantLock lock = new ReentrantLock();

	private volatile CachedToken cached;

	public KeycloakServiceAccountTokenProvider(KeycloakProperties properties, ClientHttpRequestFactory keycloakRequestFactory) {
		this.properties = properties;
		this.client = RestClient.builder()
				.requestFactory(keycloakRequestFactory)
				.baseUrl(properties.realmUrl())
				.build();
	}

	public String accessToken() {
		return valid(cached).orElseGet(this::renew);
	}

	public void invalidate() {
		this.cached = null;
	}

	private String renew() {
		lock.lock();
		try {
			return valid(cached).orElseGet(() -> {
				CachedToken token = request();
				this.cached = token;
				return token.value();
			});
		}
		finally {
			lock.unlock();
		}
	}

	private CachedToken request() {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "client_credentials");
		try {
			KeycloakTokenResponse response = client.post()
					.uri("/protocol/openid-connect/token")
					.headers(headers -> headers.setBasicAuth(encode(properties.clientId()), encode(properties.clientSecret())))
					.contentType(MediaType.APPLICATION_FORM_URLENCODED)
					.body(form)
					.retrieve()
					.body(KeycloakTokenResponse.class);
			return Optional.ofNullable(response)
					.map(token -> new CachedToken(token.accessToken(), Instant.now().plusSeconds(token.expiresIn()).minus(RENEWAL_MARGIN)))
					.orElseThrow(() -> new KeycloakIntegrationException("O Keycloak não devolveu o token da conta de serviço."));
		}
		catch (RestClientException exception) {
			throw new KeycloakIntegrationException("Não foi possível obter o token da conta de serviço no Keycloak.", exception);
		}
	}

	private static Optional<String> valid(CachedToken token) {
		return Optional.ofNullable(token).filter(CachedToken::isValid).map(CachedToken::value);
	}

	private static String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}

	private record CachedToken(String value, Instant renewAt) {

		boolean isValid() {
			return Instant.now().isBefore(renewAt);
		}

	}

}

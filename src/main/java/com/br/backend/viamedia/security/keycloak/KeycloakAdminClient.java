package com.br.backend.viamedia.security.keycloak;

import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.security.config.KeycloakProperties;
import com.br.backend.viamedia.security.dto.KeycloakCredentialRepresentation;
import com.br.backend.viamedia.security.dto.KeycloakUserRepresentation;
import com.br.backend.viamedia.security.enums.KeycloakRequiredAction;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Cliente da Admin API do Keycloak, autenticado com a conta de serviço da API (que só tem os papéis
 * {@code manage-users}, {@code view-users} e {@code query-users}). Cria identidades, envia os e-mails de
 * ativação, gere ações obrigatórias, credenciais de segundo fator e sessões.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Component
public class KeycloakAdminClient {

	private static final ParameterizedTypeReference<List<KeycloakCredentialRepresentation>> CREDENTIALS = new ParameterizedTypeReference<>() {
	};

	private static final ParameterizedTypeReference<List<KeycloakUserRepresentation>> USERS = new ParameterizedTypeReference<>() {
	};

	private final RestClient client;

	private final KeycloakProperties properties;

	private final KeycloakServiceAccountTokenProvider tokens;

	public KeycloakAdminClient(KeycloakProperties properties, KeycloakServiceAccountTokenProvider tokens, ClientHttpRequestFactory keycloakRequestFactory) {
		this.properties = properties;
		this.tokens = tokens;
		this.client = RestClient.builder()
				.requestFactory(keycloakRequestFactory)
				.baseUrl(properties.adminRealmUrl())
				.requestInterceptor((request, body, execution) -> {
					request.getHeaders().setBearerAuth(tokens.accessToken());
					return execution.execute(request, body);
				})
				.defaultStatusHandler(HttpStatusCode::isError, this::fail)
				.build();
	}

	public String createUser(KeycloakUserRepresentation user) {
		URI location = call(() -> client.post().uri("/users").body(user).retrieve().toBodilessEntity().getHeaders().getLocation());
		return Optional.ofNullable(location)
				.map(URI::getPath)
				.map(path -> path.substring(path.lastIndexOf('/') + 1))
				.orElseThrow(() -> new KeycloakIntegrationException("O Keycloak não devolveu o id da identidade criada."));
	}

	public Optional<String> findSubjectByEmail(String email) {
		List<KeycloakUserRepresentation> matches = call(() -> client.get()
				.uri(builder -> builder.path("/users").queryParam("email", email).queryParam("exact", true).queryParam("briefRepresentation", true).build())
				.retrieve()
				.body(USERS));
		return Optional.ofNullable(matches).orElse(List.of()).stream().findFirst().map(KeycloakUserRepresentation::id);
	}

	public KeycloakUserRepresentation getUser(String subject) {
		return call(() -> client.get().uri("/users/{id}", subject).retrieve().body(KeycloakUserRepresentation.class));
	}

	public void rename(String subject, String name) {
		update(subject, KeycloakUserRepresentation.named(name));
	}

	public void setEnabled(String subject, boolean enabled) {
		update(subject, KeycloakUserRepresentation.enabled(enabled));
	}

	public void requireAction(String subject, KeycloakRequiredAction action) {
		List<String> actions = new ArrayList<>(getUser(subject).pendingActions());
		actions.remove(action.name());
		actions.add(action.name());
		update(subject, KeycloakUserRepresentation.requiredActions(actions));
	}

	public void cancelAction(String subject, KeycloakRequiredAction action) {
		List<String> actions = new ArrayList<>(getUser(subject).pendingActions());
		actions.remove(action.name());
		update(subject, KeycloakUserRepresentation.requiredActions(actions));
	}

	public void sendActionsEmail(String subject, List<KeycloakRequiredAction> actions) {
		call(() -> client.put()
				.uri(builder -> builder.path("/users/{id}/execute-actions-email")
						.queryParam("lifespan", properties.actionEmailLifespan().toSeconds())
						.queryParam("client_id", properties.webClientId())
						.queryParam("redirect_uri", properties.webRedirectUri())
						.build(subject))
				.body(actions.stream().map(Enum::name).toList())
				.retrieve()
				.toBodilessEntity());
	}

	public List<KeycloakCredentialRepresentation> credentials(String subject) {
		return call(() -> Optional.ofNullable(client.get().uri("/users/{id}/credentials", subject).retrieve().body(CREDENTIALS)).orElse(List.of()));
	}

	public boolean hasOneTimePassword(String subject) {
		return credentials(subject).stream().anyMatch(KeycloakCredentialRepresentation::isOneTimePassword);
	}

	public void removeOneTimePasswords(String subject) {
		credentials(subject).stream()
				.filter(KeycloakCredentialRepresentation::isOneTimePassword)
				.forEach(credential -> call(() -> client.delete().uri("/users/{id}/credentials/{credential}", subject, credential.id()).retrieve().toBodilessEntity()));
	}

	public void logout(String subject) {
		call(() -> client.post().uri("/users/{id}/logout", subject).retrieve().toBodilessEntity());
	}

	public void deleteUser(String subject) {
		call(() -> client.delete().uri("/users/{id}", subject).retrieve().toBodilessEntity());
	}

	private void update(String subject, KeycloakUserRepresentation changes) {
		call(() -> client.put().uri("/users/{id}", subject).body(changes).retrieve().toBodilessEntity());
	}

	private <T> T call(Supplier<T> request) {
		try {
			return request.get();
		}
		catch (RestClientException exception) {
			throw new KeycloakIntegrationException("Falha na comunicação com o Keycloak.", exception);
		}
	}

	private void fail(HttpRequest request, ClientHttpResponse response) throws IOException {
		HttpStatusCode status = response.getStatusCode();
		if (status.isSameCodeAs(HttpStatus.UNAUTHORIZED)) {
			tokens.invalidate();
		}
		if (status.isSameCodeAs(HttpStatus.CONFLICT)) {
			throw new ResourceConflictException("Já existe uma identidade com este e-mail no Keycloak.");
		}
		throw new KeycloakIntegrationException("O Keycloak respondeu " + status.value() + " a " + request.getMethod() + " " + request.getURI().getPath() + ".");
	}

}

package com.br.backend.viamedia.commons.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MapSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Documentação OpenAPI da API (springdoc), publicada em {@code /v3/api-docs} e no Swagger UI só onde o
 * springdoc estiver ligado. Descreve o login pelo Keycloak (Authorization Code com PKCE), que o Swagger UI
 * usa no botão "Authorize", e o formato comum dos erros (RFC 9457 com {@code code} estável e, nos erros
 * 400, os campos inválidos em {@code fields}), acrescentado às respostas de todas as operações.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {

	private static final String SECURITY_SCHEME = "keycloak";

	private static final String PROBLEM_SCHEMA = "Problem";

	private static final String PROBLEM_MEDIA_TYPE = "application/problem+json";

	private static final Map<String, String> ERROR_RESPONSES = new TreeMap<>(Map.of(
			"400", "Pedido inválido (invalid_request): a mensagem de cada campo inválido vem em fields.",
			"401", "Sem sessão válida (invalid_token, account_not_provisioned, account_suspended, step_up_required).",
			"403", "Sem permissão (forbidden, mfa_required, account_blocked).",
			"404", "Recurso não encontrado (not_found).",
			"409", "Conflito com o estado atual (conflict).",
			"422", "Regra de negócio não cumprida (domain_rule_violation).",
			"500", "Erro interno (internal_error)."));

	@Bean
	OpenAPI viaMediaOpenApi(@Value("${via-media.security.issuer-uri}") String issuerUri) {
		String openIdConnect = issuerUri + "/protocol/openid-connect";
		OAuthFlow authorizationCode = new OAuthFlow()
				.authorizationUrl(openIdConnect + "/auth")
				.tokenUrl(openIdConnect + "/token")
				.scopes(new Scopes().addString("openid", "Identidade da pessoa"));
		SecurityScheme keycloak = new SecurityScheme()
				.type(SecurityScheme.Type.OAUTH2)
				.description("Login no Keycloak (realm via-media), com Authorization Code e PKCE.")
				.flows(new OAuthFlows().authorizationCode(authorizationCode));
		return new OpenAPI()
				.info(new Info()
						.title("API Via Media")
						.version("v1")
						.description("API da plataforma Via Media. Todos os pedidos levam o token do Keycloak (Bearer). Os erros seguem o RFC 9457 "
								+ "(application/problem+json) com um código estável em code; as listas paginadas recebem page (desde 0) e size "
								+ "(1 a 100, 20 por omissão) e devolvem content, page, size, totalElements e totalPages."))
				.components(new Components().addSecuritySchemes(SECURITY_SCHEME, keycloak))
				.addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME));
	}

	@Bean
	OpenApiCustomizer problemResponses() {
		return openApi -> {
			Optional.ofNullable(openApi.getComponents()).orElseGet(() -> openApi.components(new Components()).getComponents())
					.addSchemas(PROBLEM_SCHEMA, problemSchema());
			addProblemResponses(openApi);
		};
	}

	private static void addProblemResponses(OpenAPI openApi) {
		Optional.ofNullable(openApi.getPaths())
				.map(Paths::values)
				.<List<PathItem>>map(List::copyOf)
				.orElse(List.of())
				.stream()
				.flatMap(path -> path.readOperations().stream())
				.forEach(operation -> {
					ApiResponses responses = Optional.ofNullable(operation.getResponses()).orElseGet(ApiResponses::new);
					ERROR_RESPONSES.forEach((status, description) -> responses.putIfAbsent(status, problemResponse(description)));
					operation.setResponses(responses);
				});
	}

	private static ApiResponse problemResponse(String description) {
		Schema<Object> reference = new Schema<>().$ref("#/components/schemas/" + PROBLEM_SCHEMA);
		return new ApiResponse().description(description).content(new Content().addMediaType(PROBLEM_MEDIA_TYPE, new MediaType().schema(reference)));
	}

	private static Schema<Object> problemSchema() {
		return new ObjectSchema()
				.description("Erro no formato RFC 9457 (Problem Details), com um código estável em code.")
				.addProperty("type", new StringSchema().example("urn:via-media:problem:invalid_request"))
				.addProperty("title", new StringSchema().example("Pedido inválido"))
				.addProperty("status", new IntegerSchema().example(400))
				.addProperty("detail", new StringSchema().example("Há campos com valores inválidos."))
				.addProperty("instance", new StringSchema().example("/api/v1/admin/users"))
				.addProperty("code", new StringSchema().description("Código estável do erro, que o cliente usa para decidir o que mostrar.").example("invalid_request"))
				.addProperty("fields", new MapSchema()
						.additionalProperties(new StringSchema())
						.description("Só nos erros 400: a mensagem de cada campo ou parâmetro inválido.")
						.example(Map.of("email", "Indique um e-mail válido.")));
	}

}

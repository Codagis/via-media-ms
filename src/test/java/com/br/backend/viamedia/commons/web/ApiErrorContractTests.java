package com.br.backend.viamedia.commons.web;

import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes do contrato de erros e da documentação da API: todos os erros, incluindo os tratados pelo próprio
 * Spring, chegam em Problem Details com código estável e textos em português; os campos e parâmetros
 * inválidos vêm em {@code fields}; e o OpenAPI descreve o login pelo Keycloak e o formato dos erros.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@SpringBootTest(properties = "springdoc.api-docs.enabled=true")
@AutoConfigureMockMvc
class ApiErrorContractTests extends SecurityTestSupport {

	private static final MediaType PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON;

	@Autowired
	MockMvc mvc;

	@Test
	void malformedJsonIsInvalidRequest() throws Exception {
		mvc.perform(put("/api/v1/me/security/mfa").header(HttpHeaders.AUTHORIZATION, member()).contentType(MediaType.APPLICATION_JSON).content("{"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.title").value("Pedido inválido"));
	}

	@Test
	void unsupportedMethodHasStableCode() throws Exception {
		mvc.perform(delete("/api/v1/me").header(HttpHeaders.AUTHORIZATION, member()))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("method_not_allowed"))
				.andExpect(jsonPath("$.detail").value("Este endereço não aceita esta operação."));
	}

	@Test
	void unknownAddressIsNotFound() throws Exception {
		mvc.perform(get("/api/v1/inexistente").header(HttpHeaders.AUTHORIZATION, member()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("not_found"));
	}

	@Test
	void unsupportedContentTypeHasStableCode() throws Exception {
		mvc.perform(put("/api/v1/me/security/mfa").header(HttpHeaders.AUTHORIZATION, member()).contentType(MediaType.TEXT_PLAIN).content("sim"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.code").value("unsupported_media_type"));
	}

	@Test
	void invalidBodyFieldsComeWithPortugueseMessages() throws Exception {
		mvc.perform(post("/api/v1/admin/users").header(HttpHeaders.AUTHORIZATION, administrator()).contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"\",\"email\":\"sem-arroba\",\"roles\":[]}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.name").value("Preenchimento obrigatório."))
				.andExpect(jsonPath("$.fields.email").value("Indique um e-mail válido."))
				.andExpect(jsonPath("$.fields.organizationId").value("Preenchimento obrigatório."))
				.andExpect(jsonPath("$.fields.roles").value("Preenchimento obrigatório."));
	}

	@Test
	void invalidPageSizeComesAsFieldError() throws Exception {
		mvc.perform(get("/api/v1/admin/users").param("size", "500").header(HttpHeaders.AUTHORIZATION, administrator()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.size").value("Tem de ser menor ou igual a 100."));
	}

	@Test
	void documentationDescribesLoginAndErrors() throws Exception {
		mvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("API Via Media"))
				.andExpect(jsonPath("$.components.securitySchemes.keycloak.type").value("oauth2"))
				.andExpect(jsonPath("$.components.securitySchemes.keycloak.flows.authorizationCode.authorizationUrl")
						.value(ISSUER + "/protocol/openid-connect/auth"))
				.andExpect(jsonPath("$.components.schemas.Problem.properties.code").exists())
				.andExpect(jsonPath("$.paths['/api/v1/me'].get.responses['401'].content['application/problem+json']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/admin/users'].post.responses['400']").exists());
	}

	private String member() {
		return bearer(person(Set.of(UserRole.FLEET_MANAGER), user -> {
		}));
	}

	private String administrator() {
		return bearer(person(Set.of(UserRole.PLATFORM_ADMIN), user -> {
		}), withSecondFactor());
	}

}

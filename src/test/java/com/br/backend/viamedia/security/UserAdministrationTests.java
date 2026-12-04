package com.br.backend.viamedia.security;

import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.security.dto.KeycloakUserRepresentation;
import com.br.backend.viamedia.security.enums.KeycloakRequiredAction;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes da gestão de pessoas pela administração: criação com identidade no Keycloak e link de
 * ativação, e-mails repetidos, suspensão (que corta o acesso de imediato) e proteção contra a
 * administração suspender a própria conta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class UserAdministrationTests extends SecurityTestSupport {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void createsStaffWithIdentityAndMandatorySecondFactor() throws Exception {
		String administrator = bearer(person(Set.of(UserRole.PLATFORM_ADMIN), user -> {
		}), withSecondFactor());
		String subject = UUID.randomUUID().toString();
		String email = subject + "@viamedia.test";
		when(keycloak.createUser(any(KeycloakUserRepresentation.class))).thenReturn(subject);
		mvc.perform(post("/api/v1/admin/users").header(HttpHeaders.AUTHORIZATION, administrator).contentType(MediaType.APPLICATION_JSON)
						.content(creation(email, "PLATFORM_OPS")))
				.andExpect(status().isCreated())
				.andExpect(header().exists(HttpHeaders.LOCATION))
				.andExpect(jsonPath("$.id").exists());
		verify(keycloak).sendActionsEmail(subject,
				List.of(KeycloakRequiredAction.VERIFY_EMAIL, KeycloakRequiredAction.UPDATE_PASSWORD, KeycloakRequiredAction.CONFIGURE_TOTP));
		assertThat(users.findAuthenticatedBySubject(subject)).hasValueSatisfying(created -> {
			assertThat(created.getEmail()).isEqualTo(email);
			assertThat(created.isMfaEnabled()).isTrue();
		});
		mvc.perform(post("/api/v1/admin/users").header(HttpHeaders.AUTHORIZATION, administrator).contentType(MediaType.APPLICATION_JSON)
						.content(creation(email.toUpperCase(), "PLATFORM_OPS")))
				.andExpect(status().isConflict());
	}

	@Test
	void suspensionCutsAccessImmediately() throws Exception {
		String administrator = bearer(person(Set.of(UserRole.PLATFORM_ADMIN), user -> {
		}), withSecondFactor());
		String target = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		UUID targetId = users.findAuthenticatedBySubject(target).orElseThrow().getId();
		mvc.perform(post("/api/v1/admin/users/{id}/suspend", targetId).header(HttpHeaders.AUTHORIZATION, administrator)
						.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Fraude em investigação\"}"))
				.andExpect(status().isNoContent());
		verify(keycloak).setEnabled(target, false);
		verify(keycloak).logout(target);
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(target)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("account_suspended"));
	}

	@Test
	void administratorCannotSuspendOwnAccount() throws Exception {
		String subject = person(Set.of(UserRole.PLATFORM_ADMIN), user -> {
		});
		UUID id = users.findAuthenticatedBySubject(subject).orElseThrow().getId();
		mvc.perform(post("/api/v1/admin/users/{id}/suspend", id).header(HttpHeaders.AUTHORIZATION, bearer(subject, withSecondFactor()))
						.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Teste\"}"))
				.andExpect(status().isUnprocessableContent());
		verify(keycloak, never()).setEnabled(eq(subject), any(Boolean.class));
	}

	@Test
	void searchFiltersWithNativeQueryAndPaginates() throws Exception {
		String administrator = bearer(person(Set.of(UserRole.PLATFORM_ADMIN), user -> {
		}), withSecondFactor());
		String installer = person(Set.of(UserRole.INSTALLER, UserRole.FLEET_DRIVER), user -> user.block("Teste"));
		String marker = installer.substring(0, 8);
		mvc.perform(get("/api/v1/admin/users").header(HttpHeaders.AUTHORIZATION, administrator)
						.param("text", marker).param("role", "INSTALLER").param("status", "BLOCKED"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].email").value(installer + "@viamedia.test"))
				.andExpect(jsonPath("$.content[0].roles[0]").value("FLEET_DRIVER"))
				.andExpect(jsonPath("$.content[0].roles[1]").value("INSTALLER"))
				.andExpect(jsonPath("$.content[0].status").value("BLOCKED"))
				.andExpect(jsonPath("$.content[0].identityLinked").value(true))
				.andExpect(jsonPath("$.content[0].organizationName").value("Via Media"))
				.andExpect(jsonPath("$.content[0].createdAt").exists())
				.andExpect(jsonPath("$.content[0].roleCodes").doesNotExist());
		mvc.perform(get("/api/v1/admin/users").header(HttpHeaders.AUTHORIZATION, administrator).param("text", "%"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0));
		mvc.perform(get("/api/v1/admin/users").header(HttpHeaders.AUTHORIZATION, administrator).param("size", "1").param("page", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.size").value(1))
				.andExpect(jsonPath("$.page").value(1))
				.andExpect(jsonPath("$.content.length()").value(1));
	}

	private String creation(String email, String role) {
		UUID organizationId = organizations.findPlatformId().orElseThrow();
		return """
				{"organizationId":"%s","name":"Pessoa nova","email":"%s","roles":["%s"]}""".formatted(organizationId, email, role);
	}

}

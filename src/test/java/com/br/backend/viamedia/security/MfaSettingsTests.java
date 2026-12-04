package com.br.backend.viamedia.security;

import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.security.dto.KeycloakUserRepresentation;
import com.br.backend.viamedia.security.enums.KeycloakRequiredAction;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes das definições do segundo fator: ligar pede a configuração do TOTP no Keycloak, desligar exige
 * um login recente com o segundo fator (step-up) e termina as sessões, e a equipa da Via Media não o
 * pode desligar.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class MfaSettingsTests extends SecurityTestSupport {

	private static final String ENABLE = "{\"enabled\":true}";

	private static final String DISABLE = "{\"enabled\":false}";

	@Autowired
	MockMvc mvc;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@BeforeEach
	void identityProvider() {
		when(keycloak.getUser(anyString())).thenReturn(new KeycloakUserRepresentation(null, null, null, null, null, true, true, List.of()));
	}

	@Test
	void enablingRequiresTotpSetupOnNextLogin() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		mvc.perform(change(ENABLE, bearer(subject)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.enabled").value(true))
				.andExpect(jsonPath("$.required").value(true));
		verify(keycloak).requireAction(subject, KeycloakRequiredAction.CONFIGURE_TOTP);
		assertThat(stored(subject).isMfaEnabled()).isTrue();
	}

	@Test
	void disablingWithoutRecentSecondFactorAsksForStepUp() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), User::enableMfa);
		String stale = bearer(subject, withSecondFactor().andThen(claims -> claims.claim("auth_time", Instant.now().minus(Duration.ofHours(1)).getEpochSecond()))::apply);
		for (String authorization : List.of(bearer(subject), stale)) {
			mvc.perform(change(DISABLE, authorization))
					.andExpect(status().isUnauthorized())
					.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("max_age=300")))
					.andExpect(jsonPath("$.code").value("step_up_required"));
		}
		verify(keycloak, never()).removeOneTimePasswords(anyString());
		assertThat(stored(subject).isMfaEnabled()).isTrue();
	}

	@Test
	void disablingAfterStepUpRemovesCredentialsAndSessions() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), User::enableMfa);
		mvc.perform(change(DISABLE, bearer(subject, withSecondFactor())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.enabled").value(false));
		verify(keycloak).removeOneTimePasswords(subject);
		verify(keycloak).logout(subject);
		assertThat(stored(subject).isMfaEnabled()).isFalse();
	}

	@Test
	void platformStaffCannotDisableSecondFactor() throws Exception {
		String subject = person(Set.of(UserRole.PLATFORM_FINANCE), User::enableMfa);
		mvc.perform(change(DISABLE, bearer(subject, withSecondFactor())))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"));
		verify(keycloak, never()).removeOneTimePasswords(anyString());
	}

	@Test
	void rejectsMissingChoice() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		mvc.perform(change("{}", bearer(subject)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.enabled").exists());
	}

	private static RequestBuilder change(String body, String authorization) {
		return put("/api/v1/me/security/mfa").header(HttpHeaders.AUTHORIZATION, authorization).contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private User stored(String subject) {
		UUID id = users.findAuthenticatedBySubject(subject).orElseThrow().getId();
		return transactions.execute(status -> users.getRequired(id));
	}

}

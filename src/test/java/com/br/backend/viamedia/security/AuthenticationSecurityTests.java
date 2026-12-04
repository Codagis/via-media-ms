package com.br.backend.viamedia.security;

import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.support.SecurityTestSupport;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes da autenticação e da autorização da API com tokens reais assinados: rejeição de tokens
 * inválidos, contas não provisionadas ou suspensas, segundo fator obrigatório, contas bloqueadas,
 * níveis de acesso da administração e cabeçalhos de segurança.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthenticationSecurityTests extends SecurityTestSupport {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void rejectsRequestWithoutToken() throws Exception {
		mvc.perform(get("/api/v1/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("Bearer")))
				.andExpect(jsonPath("$.code").value("invalid_token"));
	}

	@Test
	void rejectsTokensThatAreNotAccessTokensForThisApi() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		List<String> rejected = List.of(
				bearer(subject, claims -> claims.audience("another-api")),
				bearer(subject, claims -> claims.claim("typ", "ID")),
				bearer(subject, claims -> claims.claim("typ", "Refresh")),
				bearer(subject, claims -> claims.claim("azp", "unknown-client")),
				bearer(subject, claims -> claims.issuer("https://attacker.test/realms/via-media")),
				bearer(subject, claims -> claims.expirationTime(Date.from(Instant.now().minus(Duration.ofMinutes(5))))),
				"Bearer " + sign(FOREIGN_KEY, standardClaims(subject).build()),
				"Bearer " + hmacSigned(subject),
				"Bearer não-é-um-token");
		for (String authorization : rejected) {
			mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, authorization))
					.andExpect(status().isUnauthorized())
					.andExpect(jsonPath("$.code").value("invalid_token"));
		}
	}

	@Test
	void rejectsIdentityWithoutAccount() throws Exception {
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer("00000000-0000-0000-0000-000000000000")))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("account_not_provisioned"));
	}

	@Test
	void rejectsSuspendedAccount() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> user.suspend("Fraude em investigação"));
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("account_suspended"));
	}

	@Test
	void returnsProfileWithStrictSecurityHeaders() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(subject + "@viamedia.test"))
				.andExpect(jsonPath("$.roles[0]").value("FLEET_MANAGER"))
				.andExpect(jsonPath("$.mfaEnabled").value(false))
				.andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")))
				.andExpect(header().string("X-Frame-Options", "DENY"))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(header().string("Referrer-Policy", "no-referrer"))
				.andExpect(header().string("Cache-Control", containsString("no-store")))
				.andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
	}

	@Test
	void personWithSecondFactorEnabledNeedsItBeyondSelfService() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> user.enableMfa());
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isOk());
		mvc.perform(get("/api/v1/organizations/current").header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isForbidden())
				.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("insufficient_user_authentication")))
				.andExpect(jsonPath("$.code").value("mfa_required"));
		mvc.perform(get("/api/v1/organizations/current").header(HttpHeaders.AUTHORIZATION, bearer(subject, withSecondFactor())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.type").value("PLATFORM"));
	}

	@Test
	void platformStaffAlwaysNeedsSecondFactor() throws Exception {
		String subject = person(Set.of(UserRole.PLATFORM_ADMIN), user -> {
		});
		mvc.perform(get("/api/v1/admin/users").header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("mfa_required"));
		mvc.perform(get("/api/v1/admin/users").param("size", "5").header(HttpHeaders.AUTHORIZATION, bearer(subject, withSecondFactor())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.size").value(5));
	}

	@Test
	void administrationIsClosedToOtherRoles() throws Exception {
		String customer = person(Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		mvc.perform(get("/api/v1/admin/users").header(HttpHeaders.AUTHORIZATION, bearer(customer, withSecondFactor())))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("forbidden"));
		mvc.perform(get("/actuator/info").header(HttpHeaders.AUTHORIZATION, bearer(customer, withSecondFactor())))
				.andExpect(status().isForbidden());
	}

	@Test
	void operationsCanListButNotManagePeople() throws Exception {
		String operations = person(Set.of(UserRole.PLATFORM_OPS), user -> {
		});
		String authorization = bearer(operations, withSecondFactor());
		mvc.perform(get("/api/v1/admin/users").header(HttpHeaders.AUTHORIZATION, authorization))
				.andExpect(status().isOk());
		mvc.perform(post("/api/v1/admin/users").header(HttpHeaders.AUTHORIZATION, authorization)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"organizationId\":\"01938a4e-7c00-7000-8000-000000000001\",\"name\":\"X\",\"email\":\"x@viamedia.test\",\"roles\":[\"PLATFORM_ADMIN\"]}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("forbidden"));
	}

	@Test
	void blockedAccountOnlyReadsAndManagesItself() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> user.block("Pagamentos em atraso"));
		mvc.perform(get("/api/v1/organizations/current").header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isOk());
		mvc.perform(put("/api/v1/organizations/current").header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("account_blocked"));
	}

	@Test
	void corsOnlyAllowsConfiguredOrigins() throws Exception {
		mvc.perform(options("/api/v1/me")
						.header(HttpHeaders.ORIGIN, "https://evil.test")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
				.andExpect(status().isForbidden());
		mvc.perform(options("/api/v1/me")
						.header(HttpHeaders.ORIGIN, "https://app.test")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://app.test"));
	}

	private static String hmacSigned(String subject) throws JOSEException {
		return sign(new JWSHeader(JWSAlgorithm.HS256), new MACSigner(new byte[32]), standardClaims(subject).build());
	}

}

package com.br.backend.viamedia.security;

import com.br.backend.viamedia.security.dto.KeycloakUserRepresentation;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.security.turnstile.TurnstileClient;
import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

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
 * Testes da proteção das rotas públicas: o limite de pedidos por IP no cadastro e no funil (429 com
 * {@code Retry-After}, contado à parte para cada IP, sem afetar a lista de planos) e o anti-bot do cadastro, que
 * recusa no campo um pedido não confirmado antes de chamar o Keycloak.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@SpringBootTest(properties = { "via-media.rate-limit.signups=2", "via-media.rate-limit.funnel-events=3" })
@AutoConfigureMockMvc
class PublicEndpointProtectionTests extends SecurityTestSupport {

	private static final String SIGNUP = """
			{ "type": "FLEET", "companyName": "Frota Robô, Lda.", "nif": "503004642", "companyEmail": "geral@frota-robo.pt",
			  "address": "Rua do Teste 1", "postalCode": "1000-100", "district": "Lisboa", "municipality": "Lisboa",
			  "name": "Robô", "email": "robo@frota-robo.pt", "phone": "912345678", "acceptedTerms": true, "captchaToken": "falso" }
			""";

	@Autowired
	MockMvc mvc;

	@MockitoBean
	TurnstileClient turnstile;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void funnelRequestsAreLimitedPerAddress() throws Exception {
		for (int request = 0; request < 3; request++) {
			track("10.0.0.1").andExpect(status().isOk());
		}
		track("10.0.0.1")
				.andExpect(status().isTooManyRequests())
				.andExpect(header().exists(HttpHeaders.RETRY_AFTER))
				.andExpect(jsonPath("$.code").value("too_many_requests"))
				.andExpect(jsonPath("$.detail").value("Fez demasiados pedidos seguidos. Tente de novo mais tarde."));
		track("10.0.0.2").andExpect(status().isOk());
		for (int request = 0; request < 5; request++) {
			mvc.perform(from(get("/api/v1/plans"), "10.0.0.1")).andExpect(status().isOk());
		}
	}

	@Test
	void signupAttemptsAreLimitedPerAddressEvenWhenRefused() throws Exception {
		signUp("10.0.1.1", "{}").andExpect(status().isBadRequest());
		signUp("10.0.1.1", "{}").andExpect(status().isBadRequest());
		signUp("10.0.1.1", "{}").andExpect(status().isTooManyRequests());
		signUp("10.0.1.2", "{}").andExpect(status().isBadRequest());
	}

	@Test
	void signupNotConfirmedByTheBotCheckIsRefusedOnTheField() throws Exception {
		when(turnstile.isHuman("falso", "10.0.2.1")).thenReturn(false);
		signUp("10.0.2.1", SIGNUP)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.captchaToken").value("Confirme que não é um robô e tente de novo."));
		verify(turnstile).isHuman(eq("falso"), eq("10.0.2.1"));
		verify(keycloak, never()).createUser(any(KeycloakUserRepresentation.class));
	}

	private ResultActions track(String address) throws Exception {
		return mvc.perform(from(post("/api/v1/signup/track"), address).contentType(MediaType.APPLICATION_JSON).content("{ \"type\": \"FLEET\" }"));
	}

	private ResultActions signUp(String address, String body) throws Exception {
		return mvc.perform(from(post("/api/v1/signup"), address).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private static MockHttpServletRequestBuilder from(MockHttpServletRequestBuilder request, String address) {
		return request.with(servletRequest -> {
			servletRequest.setRemoteAddr(address);
			return servletRequest;
		});
	}

}

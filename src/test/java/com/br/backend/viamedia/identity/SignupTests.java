package com.br.backend.viamedia.identity;

import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.identity.dto.OrganizationSignedUpEvent;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.security.dto.KeycloakUserRepresentation;
import com.br.backend.viamedia.security.enums.KeycloakRequiredAction;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.security.keycloak.KeycloakIntegrationException;
import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes do cadastro público de empresas (T-00.02): conta por validar com o responsável criado no Keycloak, o
 * e-mail de ativação, o aceite dos termos com as versões e o aviso de conta nova; NIF inválido ou já registado,
 * e-mails em uso, plano obrigatório e termos por aceitar recusados no campo; a lista pública de planos; e o funil
 * do cadastro. O Keycloak é simulado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
class SignupTests extends SecurityTestSupport {

	private static final String PROFESSIONAL_PLAN = "01930000-0000-7000-8000-000000000102";

	@Autowired
	MockMvc mvc;

	@Autowired
	JsonMapper json;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	ApplicationEvents events;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void validSignupCreatesPendingAccountAndSendsActivation() throws Exception {
		String subject = givenNewIdentity();
		String trackId = startTrack("AGENCY");
		Map<String, Object> body = agency();
		body.put("directBrand", true);
		body.put("email", "Gerente." + suffix() + "@Marca.pt");
		body.put("trackId", trackId);
		JsonNode created = read(signUp(body)
				.andExpect(status().isCreated())
				.andExpect(header().string(HttpHeaders.LOCATION, org.hamcrest.Matchers.endsWith("/api/v1/organizations/current")))
				.andExpect(jsonPath("$.approval").value("PENDING"))
				.andExpect(jsonPath("$.activationEmail").value(body.get("email").toString().toLowerCase())));
		UUID organizationId = UUID.fromString(created.get("organizationId").asString());
		Map<String, Object> organization = jdbc.queryForMap(
				"SELECT type, approval, direct_brand, plan_id, district, municipality, manager_email FROM organization WHERE id = ?", organizationId);
		assertThat(organization).containsEntry("type", "AGENCY").containsEntry("approval", "PENDING").containsEntry("direct_brand", true)
				.containsEntry("plan_id", UUID.fromString(PROFESSIONAL_PLAN)).containsEntry("district", "Lisboa").containsEntry("municipality", "Sintra")
				.containsEntry("manager_email", body.get("email").toString().toLowerCase());
		Map<String, Object> holder = jdbc.queryForMap(
				"SELECT usr.id, rol.role FROM \"user\" usr JOIN user_role rol ON rol.user_id = usr.id WHERE usr.organization_id = ? AND usr.external_subject = ?",
				organizationId, subject);
		assertThat(holder).containsEntry("role", "AGENCY_ADMIN");
		assertThat(jdbc.queryForMap("SELECT terms_version, privacy_version FROM terms_acceptance WHERE user_id = ?", holder.get("id")))
				.containsEntry("terms_version", "2026-12").containsEntry("privacy_version", "2026-12");
		assertThat(jdbc.queryForMap("SELECT last_step, organization_id FROM signup_track WHERE id = ?", UUID.fromString(trackId)))
				.containsEntry("last_step", "DONE").containsEntry("organization_id", organizationId);
		ArgumentCaptor<KeycloakUserRepresentation> identity = ArgumentCaptor.forClass(KeycloakUserRepresentation.class);
		verify(keycloak).createUser(identity.capture());
		assertThat(identity.getValue().requiredActions()).containsExactly("VERIFY_EMAIL", "UPDATE_PASSWORD");
		verify(keycloak).sendActionsEmail(subject, List.of(KeycloakRequiredAction.VERIFY_EMAIL, KeycloakRequiredAction.UPDATE_PASSWORD));
		assertThat(events.stream(OrganizationSignedUpEvent.class))
				.containsExactly(new OrganizationSignedUpEvent(organizationId, OrganizationType.AGENCY, body.get("companyName").toString(), true));
	}

	@Test
	void invalidOrTakenTaxNumberIsRefusedOnTheField() throws Exception {
		givenNewIdentities();
		Map<String, Object> invalid = fleet();
		invalid.put("nif", "123456780");
		signUp(invalid)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.fields.nif").value("NIF inválido: confira os algarismos."));
		Map<String, Object> first = fleet();
		signUp(first).andExpect(status().isCreated());
		Map<String, Object> sameNif = fleet();
		sameNif.put("nif", first.get("nif"));
		signUp(sameNif)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.nif").value("Já existe uma conta deste tipo com este NIF."));
		Map<String, Object> agencyWithSameNif = agency();
		agencyWithSameNif.put("nif", first.get("nif"));
		signUp(agencyWithSameNif).andExpect(status().isCreated());
		Map<String, Object> malformed = fleet();
		malformed.put("nif", "12345");
		signUp(malformed)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.nif").value("O NIF tem 9 algarismos."));
	}

	@Test
	void signupWithoutAcceptingTheTermsDoesNotProceed() throws Exception {
		Map<String, Object> body = fleet();
		body.put("acceptedTerms", false);
		signUp(body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.acceptedTerms").value("Aceite os termos de uso e a política de privacidade para continuar."));
		body.remove("acceptedTerms");
		signUp(body).andExpect(status().isBadRequest());
		verify(keycloak, never()).createUser(any(KeycloakUserRepresentation.class));
	}

	@Test
	void takenEmailsAndMissingPlanAreRefusedOnTheirFields() throws Exception {
		String existing = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		givenNewIdentities();
		Map<String, Object> first = fleet();
		signUp(first).andExpect(status().isCreated());
		Map<String, Object> body = agency();
		body.remove("planId");
		body.put("companyEmail", first.get("companyEmail").toString().toUpperCase());
		body.put("email", existing + "@viamedia.test");
		body.put("directBrand", false);
		signUp(body)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.planId").value("Escolha um dos planos disponíveis."))
				.andExpect(jsonPath("$.fields.companyEmail").value("Já existe uma conta com este e-mail."))
				.andExpect(jsonPath("$.fields.email").value("Já existe uma pessoa com este e-mail. Entre com ela ou recupere a senha."));
		Map<String, Object> fleetAsBrand = fleet();
		fleetAsBrand.put("directBrand", true);
		signUp(fleetAsBrand)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.directBrand").exists());
		Map<String, Object> unknownPlan = agency();
		unknownPlan.put("planId", UUID.randomUUID().toString());
		signUp(unknownPlan)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.planId").exists());
	}

	@Test
	void identityAlreadyInKeycloakIsRefusedOnTheEmailAndLeavesNoAccount() throws Exception {
		when(keycloak.createUser(any(KeycloakUserRepresentation.class))).thenThrow(new ResourceConflictException("Já existe uma identidade com este e-mail no Keycloak."));
		Map<String, Object> body = fleet();
		signUp(body)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.email").value("Já existe uma pessoa com este e-mail. Entre com ela ou recupere a senha."));
		assertThat(jdbc.queryForObject("SELECT count(*) FROM organization WHERE nif = ?", Long.class, body.get("nif"))).isZero();
		verify(keycloak, never()).sendActionsEmail(anyString(), anyList());
	}

	@Test
	void failedActivationEmailKeepsTheAccount() throws Exception {
		givenNewIdentities();
		doThrow(new KeycloakIntegrationException("O Keycloak não respondeu.")).when(keycloak).sendActionsEmail(anyString(), anyList());
		signUp(fleet())
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.approval").value("PENDING"));
	}

	@Test
	void independentDriverIsNotACompanySignup() throws Exception {
		Map<String, Object> body = fleet();
		body.put("type", "INDEPENDENT");
		signUp(body)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.type").value("O motorista independente regista-se na app da Via Media."));
		verify(keycloak, never()).createUser(any(KeycloakUserRepresentation.class));
	}

	@Test
	void selectablePlansArePublicWithTheirFeatures() throws Exception {
		mvc.perform(get("/api/v1/plans"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].name").value("Básico"))
				.andExpect(jsonPath("$[0].pricePerVehicle").value(3.0))
				.andExpect(jsonPath("$[1].id").value(PROFESSIONAL_PLAN))
				.andExpect(jsonPath("$[1].features", org.hamcrest.Matchers.hasItems("CAMPAIGNS", "KM_TRACKING", "NO_SHOW")));
	}

	@Test
	void signupFunnelRecordsStartAndErrorsButNotCompletion() throws Exception {
		String trackId = startTrack("FLEET");
		track(Map.of("id", trackId, "type", "FLEET", "step", "ERROR", "errorGroup", "Dados da empresa"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(trackId));
		assertThat(jdbc.queryForMap("SELECT last_step, error_group FROM signup_track WHERE id = ?", UUID.fromString(trackId)))
				.containsEntry("last_step", "ERROR").containsEntry("error_group", "Dados da empresa");
		track(Map.of("id", trackId, "type", "FLEET", "step", "DONE"))
				.andExpect(status().isUnprocessableContent());
		track(Map.of("id", UUID.randomUUID().toString(), "type", "FLEET", "step", "ERROR"))
				.andExpect(status().isNotFound());
		track(Map.of("step", "STARTED"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.type").exists());
		givenNewIdentities();
		Map<String, Object> body = fleet();
		body.put("trackId", trackId);
		signUp(body).andExpect(status().isCreated());
		track(Map.of("id", trackId, "type", "FLEET", "step", "ERROR", "errorGroup", "Senha"))
				.andExpect(status().isUnprocessableContent());
	}

	private String givenNewIdentity() {
		String subject = UUID.randomUUID().toString();
		when(keycloak.createUser(any(KeycloakUserRepresentation.class))).thenReturn(subject);
		return subject;
	}

	private void givenNewIdentities() {
		when(keycloak.createUser(any(KeycloakUserRepresentation.class))).thenAnswer(invocation -> UUID.randomUUID().toString());
	}

	private ResultActions signUp(Map<String, Object> body) throws Exception {
		return mvc.perform(post("/api/v1/signup").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
	}

	private ResultActions track(Map<String, Object> body) throws Exception {
		return mvc.perform(post("/api/v1/signup/track").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
	}

	private String startTrack(String type) throws Exception {
		return read(track(Map.of("type", type)).andExpect(status().isOk())).get("id").asString();
	}

	private JsonNode read(ResultActions result) throws Exception {
		MvcResult done = result.andReturn();
		return json.readTree(done.getResponse().getContentAsString(StandardCharsets.UTF_8));
	}

	private static Map<String, Object> agency() {
		Map<String, Object> body = company("AGENCY");
		body.put("planId", PROFESSIONAL_PLAN);
		return body;
	}

	private static Map<String, Object> fleet() {
		return company("FLEET");
	}

	private static Map<String, Object> company(String type) {
		String suffix = suffix();
		Map<String, Object> body = new HashMap<>();
		body.put("type", type);
		body.put("directBrand", false);
		body.put("companyName", "Empresa Teste " + suffix + ", Lda.");
		body.put("nif", validTaxNumber());
		body.put("companyEmail", "geral." + suffix + "@empresa.pt");
		body.put("address", "Rua do Teste 12");
		body.put("postalCode", "2710-100");
		body.put("district", "Lisboa");
		body.put("municipality", "Sintra");
		body.put("name", "Responsável Teste");
		body.put("email", "gerente." + suffix + "@empresa.pt");
		body.put("phone", "+351 912 345 678");
		body.put("acceptedTerms", true);
		return body;
	}

	private static String suffix() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

	private static String validTaxNumber() {
		String base = "5" + String.format("%07d", ThreadLocalRandom.current().nextInt(10_000_000));
		int sum = 0;
		for (int position = 0; position < 8; position++) {
			sum += Character.getNumericValue(base.charAt(position)) * (9 - position);
		}
		return base + (11 - sum % 11) % 11 % 10;
	}

}

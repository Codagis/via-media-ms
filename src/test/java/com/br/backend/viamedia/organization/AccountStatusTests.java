package com.br.backend.viamedia.organization;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.moderation.entity.AccountAlert;
import com.br.backend.viamedia.moderation.repository.AccountAlertRepository;
import com.br.backend.viamedia.organization.dto.AccountResubmittedEvent;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.security.dto.KeycloakUserRepresentation;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.Test;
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
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Year;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes do estado da conta (T-00.05): a conta suspensa não entra e vê o motivo, a bloqueada só consulta e vê a
 * página de bloqueio com os seus avisos, a recusada vê o motivo e pede nova análise, a pendente vê o que falta enviar,
 * e uma nova versão dos termos pede novo aceite. O Keycloak é simulado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
class AccountStatusTests extends SecurityTestSupport {

	@Autowired
	MockMvc mvc;

	@Autowired
	JsonMapper json;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	AccountAlertRepository alerts;

	@Autowired
	ApplicationEvents events;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void suspendedAccountIsRefusedWithTheReason() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> user.suspend("Documentos falsificados."));
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("account_suspended"))
				.andExpect(jsonPath("$.detail").value("A conta está suspensa. Motivo: Documentos falsificados. Contacte a Via Media."));
	}

	@Test
	void blockedAccountOnlyReadsAndSeesItsBlockAndAlerts() throws Exception {
		Account fleet = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER), user -> user.block("Pagamentos em atraso."));
		UUID reviewer = userOf(person(Set.of(UserRole.PLATFORM_OPS), user -> {
		}));
		AccountAlert block = alerts.saveAndFlush(AccountAlert.block(fleet.userId(), "Pagamentos em atraso.", "A conta foi bloqueada por atraso.", reviewer));
		String token = bearer(fleet.subject());

		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("BLOCKED"))
				.andExpect(jsonPath("$.statusReason").value("Pagamentos em atraso."));
		mvc.perform(post("/api/v1/vehicle-requests").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"brand\":\"Marca\",\"model\":\"Modelo\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("account_blocked"));
		mvc.perform(get("/api/v1/me/blocked-account").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reason").value("Pagamentos em atraso."))
				.andExpect(jsonPath("$.alerts[0].id").value(block.getId().toString()))
				.andExpect(jsonPath("$.alerts[0].kind").value("BLOCK"))
				.andExpect(jsonPath("$.alerts[0].active").value(true))
				.andExpect(jsonPath("$.alerts[0].seenAt").doesNotExist())
				.andExpect(jsonPath("$.alerts[0].appeal").doesNotExist())
				.andExpect(jsonPath("$.pendingPayments.count").value(0))
				.andExpect(jsonPath("$.pendingPayments.amount").value(0))
				.andExpect(jsonPath("$.history").isArray());

		String seenAt = json.readTree(mvc.perform(post("/api/v1/me/account-alerts/" + block.getId() + "/seen").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString()).get("seenAt").asString();
		assertThat(seenAt).isNotBlank();
		mvc.perform(post("/api/v1/me/account-alerts/" + block.getId() + "/seen").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.seenAt").value(seenAt));
		String someoneElse = bearer(person(Set.of(UserRole.FLEET_MANAGER), user -> {
		}));
		mvc.perform(post("/api/v1/me/account-alerts/" + block.getId() + "/seen").header(HttpHeaders.AUTHORIZATION, someoneElse))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("not_found"));
	}

	@Test
	void rejectedAccountSeesTheReasonAndAsksForANewReview() throws Exception {
		Account fleet = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		UUID reviewer = userOf(person(Set.of(UserRole.PLATFORM_OPS), user -> {
		}));
		transactions.executeWithoutResult(status -> {
			Organization organization = organizations.findById(fleet.organizationId()).orElseThrow();
			organization.reject(reviewer, "A certidão permanente está caducada.");
			organizations.save(organization);
		});
		String token = bearer(fleet.subject());

		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.approval").value("REJECTED"))
				.andExpect(jsonPath("$.approvalNote").value("A certidão permanente está caducada."));
		mvc.perform(get("/api/v1/me/account-status").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.approval").value("REJECTED"))
				.andExpect(jsonPath("$.approvalNote").value("A certidão permanente está caducada."))
				.andExpect(jsonPath("$.pending[*].code", contains("IBAN", "COMPANY_CERTIFICATE", "MANAGER_ID")));

		String driver = bearer(account(OrganizationType.FLEET, Set.of(UserRole.FLEET_DRIVER), user -> {
		}).subject());
		mvc.perform(post("/api/v1/organizations/current/resubmission").header(HttpHeaders.AUTHORIZATION, driver)).andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/organizations/current/resubmission").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.approval").value("PENDING"))
				.andExpect(jsonPath("$.approvalNote").doesNotExist());
		assertThat(jdbc.queryForMap("SELECT approval, approval_note, approved_by FROM organization WHERE id = ?", fleet.organizationId()))
				.containsEntry("approval", "PENDING").containsEntry("approval_note", null).containsEntry("approved_by", null);
		assertThat(events.stream(AccountResubmittedEvent.class)).singleElement()
				.extracting(AccountResubmittedEvent::organizationId).isEqualTo(fleet.organizationId());
		mvc.perform(post("/api/v1/organizations/current/resubmission").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Só uma conta recusada pode pedir nova análise."));
	}

	@Test
	void pendingIndependentSeesWhatIsMissingUntilItIsSent() throws Exception {
		String subject = UUID.randomUUID().toString();
		when(keycloak.createUser(any(KeycloakUserRepresentation.class))).thenReturn(subject);
		JsonNode created = json.readTree(mvc.perform(post("/api/v1/signup/independent").contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(independentSignup())))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString());
		String vehicleId = created.get("vehicleId").asString();
		String token = bearer(subject);

		mvc.perform(get("/api/v1/me/account-status").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.approval").value("PENDING"))
				.andExpect(jsonPath("$.approvalNote").doesNotExist())
				.andExpect(jsonPath("$.pending[*].code", contains("IBAN_PROOF", "CITIZEN_CARD", "VEHICLE_REGISTRATION")))
				.andExpect(jsonPath("$.pending[2].vehicleId").value(vehicleId))
				.andExpect(jsonPath("$.pending[2].plate").exists())
				.andExpect(jsonPath("$.pending[1].label").value("Cartão de Cidadão"));

		UUID driverId = userOf(subject);
		mvc.perform(post("/api/v1/documents").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(Map.of("kind", "CITIZEN_CARD", "frontFileId", storedFile(driverId), "backFileId", storedFile(driverId)))))
				.andExpect(status().isCreated());
		mvc.perform(post("/api/v1/organizations/current/iban-proof").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(Map.of("fileId", storedFile(driverId)))))
				.andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/me/account-status").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.pending[*].code", contains("VEHICLE_REGISTRATION")));
	}

	@Test
	void newTermsVersionAsksForANewAcceptance() throws Exception {
		String subject = person(Set.of(UserRole.PLATFORM_OPS), user -> {
		});
		String token = bearer(subject, withSecondFactor());
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, token)).andExpect(jsonPath("$.termsAcceptanceRequired").value(true));
		acceptTerms(token, false)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.acceptedTerms").value("Aceite os termos de uso e a política de privacidade para continuar."));
		acceptTerms(token, true).andExpect(status().isNoContent());
		acceptTerms(token, true).andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, token)).andExpect(jsonPath("$.termsAcceptanceRequired").value(false));
		assertThat(jdbc.queryForObject("SELECT count(*) FROM terms_acceptance WHERE user_id = ?", Integer.class, userOf(subject))).isEqualTo(1);
		mvc.perform(get("/api/v1/me/account-status")).andExpect(status().isUnauthorized());
	}

	private ResultActions acceptTerms(String token, boolean accepted) throws Exception {
		return mvc.perform(post("/api/v1/me/terms-acceptance").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(Map.of("acceptedTerms", accepted))));
	}

	private Account account(OrganizationType type, Set<UserRole> roles, java.util.function.Consumer<User> state) {
		String subject = UUID.randomUUID().toString();
		return transactions.execute(status -> {
			Organization organization = organizations.saveAndFlush(Organization.register(type, "Conta de teste " + suffix(), TaxNumber.of(validTaxNumber("5")),
					EmailAddress.of("conta." + suffix() + "@exemplo.pt")));
			User user = new User(organization.getId(), "Responsável de teste", EmailAddress.of(subject + "@exemplo.pt"), roles);
			user.linkIdentity(subject);
			state.accept(user);
			users.saveAndFlush(user);
			return new Account(organization.getId(), user.getId(), subject);
		});
	}

	private UUID userOf(String subject) {
		return jdbc.queryForObject("SELECT id FROM \"user\" WHERE external_subject = ?", UUID.class, subject);
	}

	private UUID storedFile(UUID uploadedBy) {
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO stored_file (id, provider, bucket, object_key, url, visibility, original_name, content_type, size_bytes, sha256, uploaded_by, status) "
				+ "VALUES (?, 'CLOUDFLARE_R2', 'privado', ?, ?, 'PRIVATE', 'documento.pdf', 'application/pdf', 10, ?, ?, 'READY')", id, "testes/" + id + ".pdf",
				"https://ficheiros.test/" + id + ".pdf", "a".repeat(64), uploadedBy);
		return id;
	}

	private static Map<String, Object> independentSignup() {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		String plate = "" + (char) ('A' + random.nextInt(26)) + (char) ('A' + random.nextInt(26)) + "-" + String.format("%02d", random.nextInt(100)) + "-"
				+ (char) ('A' + random.nextInt(26)) + (char) ('A' + random.nextInt(26));
		Map<String, Object> vehicle = new HashMap<>();
		vehicle.put("plate", plate);
		vehicle.put("brand", "Tesla");
		vehicle.put("model", "Model 3");
		vehicle.put("manufactureYear", Year.now().getValue() - 2);
		vehicle.put("bodyType", "SEDAN");
		vehicle.put("district", "Lisboa");
		vehicle.put("municipality", "Sintra");
		Map<String, Object> body = new HashMap<>();
		body.put("name", "Motorista Independente");
		body.put("email", "independente." + suffix() + "@exemplo.pt");
		body.put("phone", "+351 912 345 678");
		body.put("nif", validTaxNumber("2"));
		body.put("vatRegime", "EXEMPT");
		body.put("iban", "PT50 0002 0123 1234 5678 9015 4");
		body.put("vehicle", vehicle);
		body.put("acceptedTerms", true);
		return body;
	}

	private static String suffix() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

	private static String validTaxNumber(String prefix) {
		String base = prefix + String.format("%07d", ThreadLocalRandom.current().nextInt(10_000_000));
		int sum = 0;
		for (int position = 0; position < 8; position++) {
			sum += Character.getNumericValue(base.charAt(position)) * (9 - position);
		}
		return base + (11 - sum % 11) % 11 % 10;
	}

	private record Account(UUID organizationId, UUID userId, String subject) {
	}

}

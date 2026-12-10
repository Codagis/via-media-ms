package com.br.backend.viamedia.identity;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.PhoneNumber;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.fleet.entity.FleetInvitation;
import com.br.backend.viamedia.fleet.repository.FleetInvitationRepository;
import com.br.backend.viamedia.identity.dto.AccountActivatedEvent;
import com.br.backend.viamedia.identity.dto.FleetDriverJoinedEvent;
import com.br.backend.viamedia.identity.entity.AccountInvite;
import com.br.backend.viamedia.identity.enums.AccountInviteKind;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.repository.AccountInviteRepository;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes do registo por link de convite (T-00.04): o motorista convidado pela frota entra como
 * {@code FLEET_DRIVER} ligado a ela (com carro próprio, o IBAN fica por validar), a conta criada pela Via Media
 * nasce aprovada com o responsável, a equipa entra na conta da Via Media com os acessos do convite e o instalador
 * fica ligado à empresa de publicidade. Links inexistentes, expirados, usados ou cancelados são recusados com o
 * código certo e sem criar nada; as rotas respondem sem sessão. O Keycloak é simulado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
class InvitationTests extends SecurityTestSupport {

	@Autowired
	MockMvc mvc;

	@Autowired
	JsonMapper json;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	ApplicationEvents events;

	@Autowired
	FleetInvitationRepository fleetInvitations;

	@Autowired
	AccountInviteRepository accountInvites;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void fleetInvitationShowsTheFleetWithoutSession() throws Exception {
		UUID fleetId = fleet();
		String token = fleetInvitation(fleetId, Instant.now().plus(Duration.ofDays(7)));
		mvc.perform(get("/api/v1/invitations/" + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fleetName").value(fleetName(fleetId)))
				.andExpect(jsonPath("$.contact").value("motorista@frota.pt"));
	}

	@Test
	void driverRegisteredByTheLinkJoinsTheFleetAsFleetDriver() throws Exception {
		String subject = givenNewIdentity();
		UUID fleetId = fleet();
		String token = fleetInvitation(fleetId, Instant.now().plus(Duration.ofDays(7)));
		Map<String, Object> body = driver();
		body.put("ownCar", true);
		body.put("iban", "PT50 0002 0123 1234 5678 9015 4");
		acceptInvitation(token, body)
				.andExpect(status().isCreated())
				.andExpect(header().string(HttpHeaders.LOCATION, endsWith("/api/v1/me")))
				.andExpect(jsonPath("$.organizationId").value(fleetId.toString()))
				.andExpect(jsonPath("$.activationEmail").value(body.get("email").toString().toLowerCase()));
		Map<String, Object> driver = jdbc.queryForMap(
				"SELECT usr.id, usr.organization_id, usr.own_car, usr.iban, usr.iban_status, usr.monthly_amount, rol.role FROM \"user\" usr "
						+ "JOIN user_role rol ON rol.user_id = usr.id WHERE usr.external_subject = ?", subject);
		assertThat(driver).containsEntry("organization_id", fleetId).containsEntry("role", "FLEET_DRIVER").containsEntry("own_car", true)
				.containsEntry("iban", "PT50000201231234567890154").containsEntry("iban_status", "PENDING").containsEntry("monthly_amount", null);
		assertThat(jdbc.queryForMap("SELECT status, accepted_user_id FROM fleet_invitation WHERE token_hash = ?", hash(token)))
				.containsEntry("status", "ACCEPTED").containsEntry("accepted_user_id", driver.get("id"));
		verify(keycloak).sendActionsEmail(subject, List.of(KeycloakRequiredAction.VERIFY_EMAIL, KeycloakRequiredAction.UPDATE_PASSWORD));
		assertThat(events.stream(FleetDriverJoinedEvent.class))
				.containsExactly(new FleetDriverJoinedEvent(fleetId, (UUID) driver.get("id"), body.get("name").toString(), true));
	}

	@Test
	void usedOrExpiredLinkIsRefusedWithoutCreatingAnything() throws Exception {
		givenNewIdentity();
		UUID fleetId = fleet();
		String token = fleetInvitation(fleetId, Instant.now().plus(Duration.ofDays(7)));
		acceptInvitation(token, driver()).andExpect(status().isCreated());
		mvc.perform(get("/api/v1/invitations/" + token))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("invitation_used"));
		acceptInvitation(token, driver())
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("invitation_used"));
		String expired = fleetInvitation(fleetId, Instant.now().minus(Duration.ofMinutes(1)));
		mvc.perform(get("/api/v1/invitations/" + expired))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("invitation_expired"))
				.andExpect(jsonPath("$.detail").value("Este link expirou. Peça um novo à frota."));
		acceptInvitation(expired, driver()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("invitation_expired"));
		mvc.perform(get("/api/v1/invitations/nao-existe")).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("not_found"));
		verify(keycloak).createUser(any(KeycloakUserRepresentation.class));
	}

	@Test
	void driverDataIsCheckedOnTheFields() throws Exception {
		givenNewIdentity();
		String token = fleetInvitation(fleet(), Instant.now().plus(Duration.ofDays(7)));
		Map<String, Object> body = driver();
		body.put("ownCar", true);
		body.put("iban", "PT50 0000 0000 0000 0000 0000 0");
		acceptInvitation(token, body)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.iban").value("IBAN inválido: confira as letras e os algarismos."));
		Map<String, Object> taken = driver();
		taken.put("email", person(Set.of(UserRole.FLEET_MANAGER), user -> {
		}) + "@viamedia.test");
		acceptInvitation(token, taken)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.email").value("Já existe uma pessoa com este e-mail. Entre com ela ou recupere a senha."));
		verify(keycloak, never()).createUser(any(KeycloakUserRepresentation.class));
	}

	@Test
	void accountCreatedByViaMediaIsApprovedWhenActivated() throws Exception {
		String subject = givenNewIdentity();
		String nif = validTaxNumber();
		String token = accountInvite(AccountInviteKind.AGENCY, nif, Set.of(UserRole.AGENCY_ADMIN), null, Instant.now().plus(Duration.ofDays(7)));
		mvc.perform(get("/api/v1/account-invites/" + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.kind").value("AGENCY"))
				.andExpect(jsonPath("$.companyName").value("Agência " + nif))
				.andExpect(jsonPath("$.invitedBy").doesNotExist());
		mvc.perform(post("/api/v1/account-invites/" + token + "/accept").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(company())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.approval").value("APPROVED"))
				.andExpect(jsonPath("$.activationEmail").value("convidado." + nif + "@agencia.pt"));
		Map<String, Object> holder = jdbc.queryForMap(
				"SELECT org.type, org.approval, org.nif, org.district, usr.phone, rol.role FROM \"user\" usr JOIN organization org ON org.id = usr.organization_id "
						+ "JOIN user_role rol ON rol.user_id = usr.id WHERE usr.external_subject = ?", subject);
		assertThat(holder).containsEntry("type", "AGENCY").containsEntry("approval", "APPROVED").containsEntry("nif", nif)
				.containsEntry("district", "Lisboa").containsEntry("role", "AGENCY_ADMIN");
		assertThat(jdbc.queryForObject("SELECT status FROM account_invite WHERE token_hash = ?", String.class, hash(token))).isEqualTo("ACCEPTED");
		assertThat(events.stream(AccountActivatedEvent.class)).singleElement().extracting(AccountActivatedEvent::kind).isEqualTo(AccountInviteKind.AGENCY);
	}

	@Test
	void teamInviteJoinsViaMediaWithTheInvitedRolesAndInstallerServesTheAgency() throws Exception {
		String member = givenNewIdentity();
		String team = accountInvite(AccountInviteKind.TEAM, null, Set.of(UserRole.PLATFORM_OPS), null, Instant.now().plus(Duration.ofDays(7)));
		mvc.perform(post("/api/v1/account-invites/" + team + "/accept").contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(Map.of("name", "Pessoa da equipa", "phone", "912345678"))))
				.andExpect(status().isCreated());
		assertThat(jdbc.queryForMap("SELECT org.type, rol.role FROM \"user\" usr JOIN organization org ON org.id = usr.organization_id "
				+ "JOIN user_role rol ON rol.user_id = usr.id WHERE usr.external_subject = ?", member))
				.containsEntry("type", "PLATFORM").containsEntry("role", "PLATFORM_OPS");

		String installer = givenNewIdentity();
		UUID agencyId = organization(OrganizationType.AGENCY);
		String token = accountInvite(AccountInviteKind.INSTALLER, validTaxNumber(), Set.of(UserRole.INSTALLER), agencyId, Instant.now().plus(Duration.ofDays(7)));
		mvc.perform(get("/api/v1/account-invites/" + token)).andExpect(jsonPath("$.invitedBy").value(fleetName(agencyId)));
		mvc.perform(post("/api/v1/account-invites/" + token + "/accept").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(company())))
				.andExpect(status().isCreated());
		UUID installerOrg = jdbc.queryForObject("SELECT organization_id FROM \"user\" WHERE external_subject = ?", UUID.class, installer);
		assertThat(jdbc.queryForObject("SELECT agency_org_id FROM organization_installer WHERE installer_org_id = ?", UUID.class, installerOrg)).isEqualTo(agencyId);
	}

	@Test
	void expiredOrCancelledActivationLinkIsRefused() throws Exception {
		String expired = accountInvite(AccountInviteKind.FLEET, validTaxNumber(), Set.of(UserRole.FLEET_MANAGER), null, Instant.now().minus(Duration.ofDays(1)));
		mvc.perform(post("/api/v1/account-invites/" + expired + "/accept").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(company())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("invitation_expired"));
		String cancelled = accountInvite(AccountInviteKind.FLEET, validTaxNumber(), Set.of(UserRole.FLEET_MANAGER), null, Instant.now().plus(Duration.ofDays(7)));
		transactions.executeWithoutResult(status -> accountInvites.findById(accountInvites.findIdByTokenHash(hash(cancelled)).orElseThrow()).orElseThrow().cancel());
		mvc.perform(get("/api/v1/account-invites/" + cancelled))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("invitation_cancelled"));
		String incomplete = accountInvite(AccountInviteKind.FLEET, validTaxNumber(), Set.of(UserRole.FLEET_MANAGER), null, Instant.now().plus(Duration.ofDays(7)));
		mvc.perform(post("/api/v1/account-invites/" + incomplete + "/accept").contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(Map.of("name", "Gestor", "phone", "912345678"))))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.companyEmail").exists())
				.andExpect(jsonPath("$.fields.district").value("Indique o distrito."));
		verify(keycloak, never()).createUser(any(KeycloakUserRepresentation.class));
	}

	@Test
	void emptyActivationFormReturnsEveryFieldErrorAtOnce() throws Exception {
		String company = accountInvite(AccountInviteKind.FLEET, validTaxNumber(), Set.of(UserRole.FLEET_MANAGER), null, Instant.now().plus(Duration.ofDays(7)));
		Map<String, Object> empty = new HashMap<>();
		for (String field : List.of("name", "phone", "companyEmail", "address", "postalCode", "district", "municipality")) {
			empty.put(field, "");
		}
		mvc.perform(post("/api/v1/account-invites/" + company + "/accept").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(empty)))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.name").value("Indique o seu nome."))
				.andExpect(jsonPath("$.fields.phone").value("Indique o telefone."))
				.andExpect(jsonPath("$.fields.companyEmail").value("Indique um e-mail válido da empresa."))
				.andExpect(jsonPath("$.fields.address").value("Indique a morada."))
				.andExpect(jsonPath("$.fields.postalCode").value("Indique o código postal."))
				.andExpect(jsonPath("$.fields.district").value("Indique o distrito."))
				.andExpect(jsonPath("$.fields.municipality").value("Indique o concelho."));
		Map<String, Object> badPostalCode = new HashMap<>(company());
		badPostalCode.put("postalCode", "1000");
		mvc.perform(post("/api/v1/account-invites/" + company + "/accept").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(badPostalCode)))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.postalCode").value("Use o formato 1234-567."));

		String driverLink = fleetInvitation(fleet(), Instant.now().plus(Duration.ofDays(7)));
		mvc.perform(post("/api/v1/invitations/" + driverLink + "/accept").contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(Map.of("name", "", "email", "", "phone", "", "ownCar", true, "iban", ""))))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.name").value("Indique o seu nome."))
				.andExpect(jsonPath("$.fields.email").value("Indique o seu e-mail."))
				.andExpect(jsonPath("$.fields.phone").value("Indique o telefone."))
				.andExpect(jsonPath("$.fields.iban").value("Indique o IBAN onde recebe da frota."));
		verify(keycloak, never()).createUser(any(KeycloakUserRepresentation.class));
	}

	private ResultActions acceptInvitation(String token, Map<String, Object> body) throws Exception {
		return mvc.perform(post("/api/v1/invitations/" + token + "/accept").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
	}

	private String givenNewIdentity() {
		String subject = UUID.randomUUID().toString();
		when(keycloak.createUser(any(KeycloakUserRepresentation.class))).thenReturn(subject);
		return subject;
	}

	private UUID fleet() {
		return organization(OrganizationType.FLEET);
	}

	private UUID organization(OrganizationType type) {
		String nif = validTaxNumber();
		return transactions.execute(status -> organizations.save(
				Organization.register(type, "Conta " + nif, TaxNumber.of(nif), EmailAddress.of("conta." + nif + "@exemplo.pt"))).getId());
	}

	private String fleetName(UUID organizationId) {
		return jdbc.queryForObject("SELECT name FROM organization WHERE id = ?", String.class, organizationId);
	}

	private String fleetInvitation(UUID fleetId, Instant expiresAt) {
		String token = UUID.randomUUID().toString();
		transactions.executeWithoutResult(status -> fleetInvitations.save(
				new FleetInvitation(fleetId, EmailAddress.of("motorista@frota.pt"), Sha256Digest.digestOf(token), expiresAt)));
		return token;
	}

	private String accountInvite(AccountInviteKind kind, String nif, Set<UserRole> roles, UUID agencyId, Instant expiresAt) {
		String token = UUID.randomUUID().toString();
		String creator = person(Set.of(UserRole.PLATFORM_ADMIN), user -> {
		});
		UUID createdBy = jdbc.queryForObject("SELECT id FROM \"user\" WHERE external_subject = ?", UUID.class, creator);
		String name = Optional.ofNullable(nif).orElseGet(() -> UUID.randomUUID().toString().substring(0, 8));
		transactions.executeWithoutResult(status -> {
			AccountInvite invite = new AccountInvite(kind, "Convidado", EmailAddress.of("convidado." + name + "@agencia.pt"), roles,
					Sha256Digest.digestOf(token), expiresAt, createdBy);
			invite.describeCompany(Optional.ofNullable(nif).map(value -> "Agência " + value).orElse(null), Optional.ofNullable(nif).map(TaxNumber::of).orElse(null),
					PhoneNumber.of("912345678"), agencyId);
			accountInvites.save(invite);
		});
		return token;
	}

	private static String hash(String token) {
		return Sha256Digest.digestOf(token).value();
	}

	private static Map<String, Object> driver() {
		Map<String, Object> body = new HashMap<>();
		body.put("name", "Motorista Convidado");
		body.put("email", "Motorista." + UUID.randomUUID().toString().substring(0, 8) + "@Exemplo.pt");
		body.put("phone", "+351 912 345 678");
		body.put("ownCar", false);
		return body;
	}

	private static Map<String, Object> company() {
		return Map.of("name", "Responsável Convidado", "phone", "912345678", "companyEmail", "geral." + UUID.randomUUID().toString().substring(0, 8) + "@exemplo.pt",
				"address", "Rua do Convite 1", "postalCode", "1000-100", "district", "Lisboa", "municipality", "Lisboa");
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

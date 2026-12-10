package com.br.backend.viamedia.identity;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.dto.AccountClosedEvent;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.support.CampaignTestData;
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

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes do meu perfil e segurança (T-01.01): editar o contacto (telefone inválido recusado no campo), o e-mail
 * confirmado no Keycloak, o segundo fator da equipa da Via Media (422), as preferências de notificação, a exportação
 * dos dados e o encerramento da conta (recusado com campanhas em curso ou pagamentos pendentes; anonimiza os dados
 * pessoais e guarda o NIF). O Keycloak é simulado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
class ProfileAndSecurityTests extends SecurityTestSupport {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	ApplicationEvents events;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void contactIsCheckedOnTheFieldsAndSavedInBothPlaces() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		String token = bearer(subject);

		changeContact(token, "{\"name\":\"\",\"phone\":\"912\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.name").value("Indique o nome."))
				.andExpect(jsonPath("$.fields.phone").value("Telefone inválido: indique o indicativo e um número de 9 a 12 algarismos."));
		changeContact(token, "{\"name\":\"Ana\",\"phone\":\"+351 012345678\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.phone").exists());
		changeContact(token, "{\"name\":\"" + "a".repeat(151) + "\",\"phone\":\"+351 912345678\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.name").value("O nome tem no máximo 150 caracteres."));
		verify(keycloak, never()).rename(anyString(), anyString());

		changeContact(token, "{\"name\":\"  Ana Nova  \",\"phone\":\"+351 912345678\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Ana Nova"))
				.andExpect(jsonPath("$.phone").value("+351912345678"));
		verify(keycloak).rename(subject, "Ana Nova");
		changeContact(token, "{\"name\":\"Ana Nova\",\"phone\":\"+44 712345678901\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.phone").value("+44712345678901"));
		mvc.perform(put("/api/v1/me/contact").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
	}

	@Test
	void emailConfirmedInKeycloakReplacesTheAccountEmail() throws Exception {
		String subject = person(Set.of(UserRole.ADVERTISER_USER), user -> {
		});
		String unconfirmed = "por-confirmar." + suffix() + "@exemplo.pt";
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(subject, claims -> claims.claim("email", unconfirmed).claim("email_verified", false))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(subject + "@viamedia.test"));

		String confirmed = "novo." + suffix() + "@exemplo.pt";
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(subject, claims -> claims.claim("email", confirmed).claim("email_verified", true))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(confirmed));
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(subject))).andExpect(jsonPath("$.email").value(confirmed));
	}

	@Test
	void platformStaffCannotDisableSecondFactorEvenWithoutRecentLogin() throws Exception {
		String subject = person(Set.of(UserRole.PLATFORM_OPS), User::enableMfa);
		String stale = bearer(subject, withSecondFactor().andThen(claims -> claims.claim("auth_time", Instant.now().minus(Duration.ofHours(1)).getEpochSecond()))::apply);
		mvc.perform(put("/api/v1/me/security/mfa").header(HttpHeaders.AUTHORIZATION, stale).contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("O segundo fator é obrigatório para a equipa da Via Media."));
		verify(keycloak, never()).removeOneTimePasswords(anyString());
	}

	@Test
	void onlyNewCampaignsAndMarketingCanBeSwitchedOff() throws Exception {
		String token = bearer(person(Set.of(UserRole.INDEPENDENT_DRIVER), user -> {
		}));
		mvc.perform(get("/api/v1/me/notification-preferences").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(6))
				.andExpect(jsonPath("$[0].code").value("NEW_CAMPAIGNS"))
				.andExpect(jsonPath("$[0].optional").value(true))
				.andExpect(jsonPath("$[0].enabled").value(true))
				.andExpect(jsonPath("$[3].code").value("PAYMENTS"))
				.andExpect(jsonPath("$[3].optional").value(false));

		mvc.perform(put("/api/v1/me/notification-preferences").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"newCampaigns\":false,\"marketing\":false}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].enabled").value(false))
				.andExpect(jsonPath("$[1].code").value("MARKETING"))
				.andExpect(jsonPath("$[1].enabled").value(false))
				.andExpect(jsonPath("$[2].enabled").value(true))
				.andExpect(jsonPath("$[5].code").value("BLOCKS"))
				.andExpect(jsonPath("$[5].enabled").value(true));
		mvc.perform(put("/api/v1/me/notification-preferences").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
						.content("{\"newCampaigns\":true}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.marketing").value("Indique se quer receber os avisos de marketing."));
	}

	@Test
	void exportHasOnlyTheOwnData() throws Exception {
		Account driver = account(OrganizationType.INDEPENDENT, Set.of(UserRole.INDEPENDENT_DRIVER));
		Account other = account(OrganizationType.INDEPENDENT, Set.of(UserRole.INDEPENDENT_DRIVER));
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN));
		UUID campaign = CampaignTestData.campaign(jdbc, agency.organizationId(), "COMPLETED", LocalDate.now().minusDays(5));
		CampaignTestData.participation(jdbc, campaign, driver.organizationId(), driver.userId(), "COMPLETED");
		CampaignTestData.participation(jdbc, campaign, other.organizationId(), other.userId(), "COMPLETED");
		jdbc.update("INSERT INTO payout_request (id, beneficiary_org_id, campaign_id, installment, period_from, period_to, due_on, amount, status, paid_by, paid_at) "
				+ "VALUES (?, ?, ?, 1, current_date - 30, current_date, current_date, 120, 'PAID', 'VIA_MEDIA', now())", UUID.randomUUID(), driver.organizationId(), campaign);
		String token = bearer(driver.subject());
		mvc.perform(post("/api/v1/me/terms-acceptance").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
				.content("{\"acceptedTerms\":true}")).andExpect(status().isNoContent());

		mvc.perform(get("/api/v1/me/data-export").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, startsWith("attachment; filename=\"via-media-os-meus-dados-")))
				.andExpect(jsonPath("$.profile.email").value(driver.subject() + "@exemplo.pt"))
				.andExpect(jsonPath("$.profile.organizationType").value("INDEPENDENT"))
				.andExpect(jsonPath("$.vehicles.length()").value(1))
				.andExpect(jsonPath("$.campaigns.length()").value(1))
				.andExpect(jsonPath("$.campaigns[0].campaignTitle").value("Campanha de teste"))
				.andExpect(jsonPath("$.payments.length()").value(1))
				.andExpect(jsonPath("$.payments[0].source").value("CAMPAIGN"))
				.andExpect(jsonPath("$.payments[0].amount").value(120))
				.andExpect(jsonPath("$.consents.length()").value(1));
	}

	@Test
	void closingIsRefusedWithCampaignsInProgressOrPendingPayments() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN));
		CampaignTestData.campaign(jdbc, agency.organizationId(), "ACTIVE", LocalDate.now().plusDays(20));
		closeAccount(bearer(agency.subject()), true)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value(containsString("Tem campanhas em curso")));

		Account driver = account(OrganizationType.INDEPENDENT, Set.of(UserRole.INDEPENDENT_DRIVER));
		UUID ended = CampaignTestData.campaign(jdbc, agency.organizationId(), "COMPLETED", LocalDate.now().minusDays(5));
		jdbc.update("INSERT INTO payout_request (id, beneficiary_org_id, campaign_id, installment, period_from, period_to, due_on, amount, paid_by) "
				+ "VALUES (?, ?, ?, 1, current_date - 30, current_date, current_date, 120, 'VIA_MEDIA')", UUID.randomUUID(), driver.organizationId(), ended);
		closeAccount(bearer(driver.subject()), true)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Tem pagamentos por receber ou por pagar: só pode encerrar a conta depois de ficarem resolvidos."));

		Account fleetDriver = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_DRIVER));
		UUID running = CampaignTestData.campaign(jdbc, agency.organizationId(), "ACTIVE", LocalDate.now().plusDays(20));
		CampaignTestData.participation(jdbc, running, fleetDriver.organizationId(), fleetDriver.userId(), "ACTIVE");
		closeAccount(bearer(fleetDriver.subject()), true)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Tem campanhas em curso: só pode encerrar a conta depois de elas terminarem ou de desistir delas."));

		String staff = person(Set.of(UserRole.PLATFORM_OPS), User::enableMfa);
		closeAccount(bearer(staff, withSecondFactor()), true)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("A conta da equipa da Via Media é encerrada pela administração."));
		closeAccount(bearer(driver.subject()), false)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.confirmed").exists());
		verify(keycloak, never()).deleteUser(anyString());
	}

	@Test
	void closingAnonymizesThePersonAndKeepsTheTaxNumber() throws Exception {
		Account driver = account(OrganizationType.INDEPENDENT, Set.of(UserRole.INDEPENDENT_DRIVER));
		String token = bearer(driver.subject());

		closeAccount(token, true).andExpect(status().isNoContent());

		Map<String, Object> user = jdbc.queryForMap("SELECT name, email, phone, nif, status, closed_at, external_subject FROM \"user\" WHERE id = ?", driver.userId());
		assertThat(user.get("name")).isEqualTo("Conta encerrada");
		assertThat((String) user.get("email")).startsWith("encerrada-").endsWith("@conta-encerrada.invalid");
		assertThat(user.get("phone")).isNull();
		assertThat(user.get("nif")).isEqualTo(driver.taxNumber());
		assertThat(user.get("status")).isEqualTo("CLOSED");
		assertThat(user.get("closed_at")).isNotNull();
		assertThat(user.get("external_subject")).isNull();
		Map<String, Object> organization = jdbc.queryForMap("SELECT name, email, nif FROM organization WHERE id = ?", driver.organizationId());
		assertThat(organization.get("name")).isEqualTo("Conta encerrada");
		assertThat(organization.get("email")).isEqualTo(user.get("email"));
		assertThat(organization.get("nif")).isNotNull();
		assertThat(events.stream(AccountClosedEvent.class)).containsExactly(new AccountClosedEvent(driver.userId(), driver.organizationId(), true));
		verify(keycloak).deleteUser(driver.subject());

		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isUnauthorized());
	}

	@Test
	void closingOneMemberKeepsTheCompanyData() throws Exception {
		Account fleet = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER));
		UUID colleague = transactions.execute(status -> users.saveAndFlush(
				new User(fleet.organizationId(), "Colega", EmailAddress.of("colega." + suffix() + "@exemplo.pt"), Set.of(UserRole.FLEET_DRIVER))).getId());
		String companyName = jdbc.queryForObject("SELECT name FROM organization WHERE id = ?", String.class, fleet.organizationId());

		closeAccount(bearer(fleet.subject()), true).andExpect(status().isNoContent());

		assertThat(jdbc.queryForObject("SELECT name FROM organization WHERE id = ?", String.class, fleet.organizationId())).isEqualTo(companyName);
		assertThat(jdbc.queryForObject("SELECT status FROM \"user\" WHERE id = ?", String.class, colleague)).isEqualTo("ACTIVE");
		assertThat(events.stream(AccountClosedEvent.class)).containsExactly(new AccountClosedEvent(fleet.userId(), fleet.organizationId(), false));
	}

	private ResultActions changeContact(String token, String body) throws Exception {
		return mvc.perform(put("/api/v1/me/contact").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions closeAccount(String token, boolean confirmed) throws Exception {
		return mvc.perform(post("/api/v1/me/account-closure").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
				.content("{\"confirmed\":" + confirmed + "}"));
	}

	private Account account(OrganizationType type, Set<UserRole> roles) {
		String subject = UUID.randomUUID().toString();
		String taxNumber = validTaxNumber("2");
		Consumer<User> profile = user -> user.changeProfile("Pessoa " + suffix(), null, TaxNumber.of(taxNumber));
		return transactions.execute(status -> {
			Organization organization = organizations.saveAndFlush(Organization.register(type, "Conta de teste " + suffix(), TaxNumber.of(validTaxNumber("5")),
					EmailAddress.of("conta." + suffix() + "@exemplo.pt")));
			User user = new User(organization.getId(), "Pessoa de teste", EmailAddress.of(subject + "@exemplo.pt"), roles);
			user.linkIdentity(subject);
			profile.accept(user);
			users.saveAndFlush(user);
			return new Account(organization.getId(), user.getId(), subject, taxNumber);
		});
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

	private record Account(UUID organizationId, UUID userId, String subject, String taxNumber) {
	}

}

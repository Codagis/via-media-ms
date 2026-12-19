package com.br.backend.viamedia.identity;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.dto.InstallerInvitedEvent;
import com.br.backend.viamedia.identity.dto.InstallerLinkedEvent;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.ServicePackage;
import com.br.backend.viamedia.security.dto.KeycloakUserRepresentation;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.support.SecurityTestSupport;
import com.jayway.jsonpath.JsonPath;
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

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes dos instaladores da agência (T-02.06): um instalador novo recebe o convite e, ao ativar, fica ligado à
 * agência; outra agência que o regista pelo NIF fica ligada também, e cada uma só o vê na sua lista; os erros vêm por
 * campo; a ligação remove-se; a função Instaladores tem de estar no plano (planos da seed); só a agência chega a estas rotas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
class AgencyInstallerTests extends SecurityTestSupport {

	private static final String INSTALLERS = "/api/v1/agency/installers";

	private static final UUID PLAN_WITH_INSTALLERS = UUID.fromString("01930000-0000-7000-8000-000000000103");

	private static final UUID PLAN_WITHOUT_INSTALLERS = UUID.fromString("01930000-0000-7000-8000-000000000101");

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	ApplicationEvents events;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void newInstallerIsInvitedAndAnotherAgencyLinksItByTaxNumber() throws Exception {
		Account agencyA = agency(PLAN_WITH_INSTALLERS, user -> {
		});
		Account agencyB = agency(PLAN_WITH_INSTALLERS, user -> {
		});
		String nif = validTaxNumber();
		String email = "instalador." + suffix() + "@exemplo.pt";

		mvc.perform(get(INSTALLERS + "/lookup").param("nif", nif).header(HttpHeaders.AUTHORIZATION, bearer(agencyA.subject())))
				.andExpect(status().isNotFound());
		String created = register(agencyA.subject(), """
				{"nif":"%s","companyName":"Vinis do Norte","name":"Rui Instalador","email":"%s","phone":"912 345 678"}""".formatted(nif, email))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.linked").doesNotExist())
				.andExpect(jsonPath("$.invite.companyName").value("Vinis do Norte"))
				.andExpect(jsonPath("$.invite.nif").value(nif))
				.andExpect(jsonPath("$.invite.email").value(email))
				.andExpect(jsonPath("$.invite.phone").value("912345678"))
				.andExpect(jsonPath("$.invite.createdByName").value("Pessoa de teste"))
				.andExpect(jsonPath("$.invite.expiresAt").exists())
				.andExpect(jsonPath("$.activationPath").value(org.hamcrest.Matchers.startsWith("/ativar/")))
				.andReturn().getResponse().getContentAsString();
		String token = JsonPath.<String>read(created, "$.activationPath").substring("/ativar/".length());
		assertThat(events.stream(InstallerInvitedEvent.class)).singleElement()
				.satisfies(event -> assertThat(event.agencyOrgId()).isEqualTo(agencyA.organizationId()))
				.satisfies(event -> assertThat(event.email()).isEqualTo(email));
		mvc.perform(get(INSTALLERS).header(HttpHeaders.AUTHORIZATION, bearer(agencyA.subject())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.linked.length()").value(0))
				.andExpect(jsonPath("$.invites.length()").value(1))
				.andExpect(jsonPath("$.invites[0].nif").value(nif));
		register(agencyA.subject(), """
				{"nif":"%s","companyName":"Vinis do Norte","name":"Rui","email":"outro.%s@exemplo.pt","phone":"912345678"}""".formatted(nif, suffix()))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.nif").value("Já enviou um convite a este instalador."));

		when(keycloak.createUser(any(KeycloakUserRepresentation.class))).thenReturn(UUID.randomUUID().toString());
		mvc.perform(post("/api/v1/account-invites/" + token + "/accept").contentType(MediaType.APPLICATION_JSON).content("""
				{"name":"Rui Instalador","phone":"912345678","companyEmail":"geral.%s@exemplo.pt","address":"Rua do Vinil, 3","postalCode":"4000-001",
				"district":"Porto","municipality":"Porto"}""".formatted(suffix())))
				.andExpect(status().isCreated());
		UUID installerId = jdbc.queryForObject("SELECT id FROM organization WHERE type = 'INSTALLER_COMPANY' AND nif = ?", UUID.class, nif);

		mvc.perform(get(INSTALLERS).header(HttpHeaders.AUTHORIZATION, bearer(agencyA.subject())))
				.andExpect(jsonPath("$.invites.length()").value(0))
				.andExpect(jsonPath("$.linked.length()").value(1))
				.andExpect(jsonPath("$.linked[0].id").value(installerId.toString()))
				.andExpect(jsonPath("$.linked[0].users[0]").value("Rui Instalador"));
		mvc.perform(get(INSTALLERS).header(HttpHeaders.AUTHORIZATION, bearer(agencyB.subject())))
				.andExpect(jsonPath("$.linked.length()").value(0));
		mvc.perform(get(INSTALLERS + "/lookup").param("nif", nif).header(HttpHeaders.AUTHORIZATION, bearer(agencyB.subject())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(installerId.toString()))
				.andExpect(jsonPath("$.name").value("Vinis do Norte"))
				.andExpect(jsonPath("$.linked").value(false));

		register(agencyB.subject(), """
				{"nif":"%s"}""".formatted(nif))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.linked.id").value(installerId.toString()))
				.andExpect(jsonPath("$.invite").doesNotExist())
				.andExpect(jsonPath("$.activationPath").doesNotExist());
		assertThat(events.stream(InstallerLinkedEvent.class)).singleElement()
				.satisfies(event -> assertThat(event.agencyOrgId()).isEqualTo(agencyB.organizationId()));
		assertThat(jdbc.queryForList("SELECT agency_org_id FROM organization_installer WHERE installer_org_id = ?", UUID.class, installerId))
				.containsExactlyInAnyOrder(agencyA.organizationId(), agencyB.organizationId());
		register(agencyB.subject(), """
				{"nif":"%s"}""".formatted(nif))
				.andExpect(status().isConflict());
		mvc.perform(get(INSTALLERS + "/lookup").param("nif", nif).header(HttpHeaders.AUTHORIZATION, bearer(agencyB.subject())))
				.andExpect(jsonPath("$.linked").value(true));
	}

	@Test
	void invalidDataComesBackFieldByField() throws Exception {
		Account agency = agency(PLAN_WITH_INSTALLERS, user -> {
		});
		mvc.perform(get(INSTALLERS + "/lookup").param("nif", "123456780").header(HttpHeaders.AUTHORIZATION, bearer(agency.subject())))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.nif").value("NIF inválido: confira os algarismos."));
		register(agency.subject(), "{}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.nif").value("Indique o NIF."));
		register(agency.subject(), """
				{"nif":"%s","email":"%s@exemplo.pt","phone":"12"}""".formatted(validTaxNumber(), agency.subject()))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.fields.companyName").value("Indique o nome da empresa instaladora."))
				.andExpect(jsonPath("$.fields.name").value("Indique o nome da pessoa a convidar."))
				.andExpect(jsonPath("$.fields.email").value("Já existe uma conta com este e-mail."))
				.andExpect(jsonPath("$.fields.phone").value("Indique um telefone válido."));
		assertThat(events.stream(InstallerInvitedEvent.class)).isEmpty();
	}

	@Test
	void linkIsRemovedOnlyByTheAgencyItBelongsTo() throws Exception {
		Account agencyA = agency(PLAN_WITH_INSTALLERS, user -> {
		});
		Account agencyB = agency(PLAN_WITH_INSTALLERS, user -> {
		});
		UUID installerId = installer(agencyA.organizationId(), agencyB.organizationId());

		mvc.perform(delete(INSTALLERS + "/{id}", UUID.randomUUID()).header(HttpHeaders.AUTHORIZATION, bearer(agencyA.subject())))
				.andExpect(status().isNotFound());
		mvc.perform(delete(INSTALLERS + "/{id}", installerId).header(HttpHeaders.AUTHORIZATION, bearer(agencyA.subject())))
				.andExpect(status().isNoContent());
		mvc.perform(delete(INSTALLERS + "/{id}", installerId).header(HttpHeaders.AUTHORIZATION, bearer(agencyA.subject())))
				.andExpect(status().isNotFound());
		assertThat(jdbc.queryForList("SELECT agency_org_id FROM organization_installer WHERE installer_org_id = ?", UUID.class, installerId))
				.containsExactly(agencyB.organizationId());
		mvc.perform(get(INSTALLERS).header(HttpHeaders.AUTHORIZATION, bearer(agencyB.subject())))
				.andExpect(jsonPath("$.linked[0].id").value(installerId.toString()));
	}

	@Test
	void onlyAgenciesWithTheInstallersFeatureReachTheseRoutes() throws Exception {
		Account withoutFeature = agency(PLAN_WITHOUT_INSTALLERS, user -> {
		});
		Account blocked = agency(PLAN_WITH_INSTALLERS, user -> user.block("Teste"));
		String installerUser = person(Set.of(UserRole.INSTALLER), user -> {
		});
		String nif = validTaxNumber();

		mvc.perform(get(INSTALLERS)).andExpect(status().isUnauthorized());
		mvc.perform(get(INSTALLERS).header(HttpHeaders.AUTHORIZATION, bearer(installerUser))).andExpect(status().isForbidden());
		mvc.perform(get(INSTALLERS + "/lookup").param("nif", nif).header(HttpHeaders.AUTHORIZATION, bearer(installerUser))).andExpect(status().isForbidden());
		register(installerUser, "{\"nif\":\"%s\"}".formatted(nif)).andExpect(status().isForbidden());
		register(withoutFeature.subject(), "{\"nif\":\"%s\"}".formatted(nif))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("A gestão de instaladores não está incluída no seu plano."));
		register(blocked.subject(), "{\"nif\":\"%s\"}".formatted(nif))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("account_blocked"));
		mvc.perform(get(INSTALLERS).header(HttpHeaders.AUTHORIZATION, bearer(withoutFeature.subject()))).andExpect(status().isOk());
		verify(keycloak, never()).createUser(any(KeycloakUserRepresentation.class));
	}

	private ResultActions register(String subject, String json) throws Exception {
		return mvc.perform(post(INSTALLERS).header(HttpHeaders.AUTHORIZATION, bearer(subject)).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private UUID installer(UUID... agencies) {
		return transactions.execute(status -> {
			Organization installer = Organization.register(OrganizationType.INSTALLER_COMPANY, "Instaladora " + suffix(), TaxNumber.of(validTaxNumber()),
					EmailAddress.of("instaladora." + suffix() + "@exemplo.pt"));
			for (UUID agency : agencies) {
				installer.serveAgency(agency);
			}
			return organizations.saveAndFlush(installer).getId();
		});
	}

	private Account agency(UUID planId, Consumer<User> userState) {
		String subject = UUID.randomUUID().toString();
		UUID organizationId = transactions.execute(status -> {
			Organization agency = Organization.register(OrganizationType.AGENCY, "Agência " + suffix(), TaxNumber.of(validTaxNumber()),
					EmailAddress.of("agencia." + suffix() + "@exemplo.pt"));
			agency.subscribe(planId, ServicePackage.WITH_PAYMENTS, false);
			return organizations.saveAndFlush(agency).getId();
		});
		transactions.executeWithoutResult(status -> {
			User user = new User(organizationId, "Pessoa de teste", EmailAddress.of(subject + "@exemplo.pt"), Set.of(UserRole.AGENCY_ADMIN));
			user.linkIdentity(subject);
			users.saveAndFlush(user);
			userState.accept(user);
			users.saveAndFlush(user);
		});
		return new Account(organizationId, subject);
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

	private record Account(UUID organizationId, String subject) {
	}

}

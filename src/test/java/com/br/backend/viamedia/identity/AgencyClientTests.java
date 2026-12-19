package com.br.backend.viamedia.identity;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.dto.ClientBrandRegisteredEvent;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.security.dto.KeycloakUserRepresentation;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.security.enums.KeycloakRequiredAction;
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

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes dos clientes (marcas) da agência (T-02.05): a marca registada nasce por validar, aparece na lista e na fila
 * da Via Media, o utilizador dela recebe o convite e vê a validação pendente; os erros vêm por campo; o NIF e o e-mail
 * não mudam na correção; cada agência só vê e altera as suas marcas; só a agência chega a estas rotas e a marca com
 * contrato direto não regista clientes.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
class AgencyClientTests extends SecurityTestSupport {

	private static final String CLIENTS = "/api/v1/agency/clients";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	ApplicationEvents events;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void registeredBrandIsPendingListedAndItsUserIsInvited() throws Exception {
		Account agency = agency(Set.of(UserRole.AGENCY_USER), organization -> {
		});
		String brandSubject = UUID.randomUUID().toString();
		String email = "marca." + suffix() + "@exemplo.pt";
		String nif = validTaxNumber();
		when(keycloak.createUser(any(KeycloakUserRepresentation.class))).thenReturn(brandSubject);

		register(agency.subject(), """
				{"name":"Marca Cliente","nif":"%s","email":"%s","address":"Rua Augusta, 1","postalCode":"1100-048","district":"Lisboa",
				"municipality":"Lisboa","managerName":"Ana Marca","managerPhone":"912 345 678"}""".formatted(nif, email.toUpperCase()))
				.andExpect(status().isCreated())
				.andExpect(header().exists(HttpHeaders.LOCATION))
				.andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.name").value("Marca Cliente"))
				.andExpect(jsonPath("$.nif").value(nif))
				.andExpect(jsonPath("$.email").value(email))
				.andExpect(jsonPath("$.managerName").value("Ana Marca"))
				.andExpect(jsonPath("$.managerEmail").value(email))
				.andExpect(jsonPath("$.managerPhone").value("912345678"))
				.andExpect(jsonPath("$.municipality").value("Lisboa"))
				.andExpect(jsonPath("$.approval").value("PENDING"))
				.andExpect(jsonPath("$.campaigns").value(0));

		verify(keycloak).sendActionsEmail(brandSubject, List.of(KeycloakRequiredAction.VERIFY_EMAIL, KeycloakRequiredAction.UPDATE_PASSWORD));
		UUID brandId = jdbc.queryForObject("SELECT organization_id FROM \"user\" WHERE external_subject = ?", UUID.class, brandSubject);
		assertThat(jdbc.queryForMap("SELECT type, approval, agency_org_id FROM organization WHERE id = ?", brandId))
				.containsEntry("type", "ADVERTISER").containsEntry("approval", "PENDING").containsEntry("agency_org_id", agency.organizationId());
		assertThat(users.findAuthenticatedBySubject(brandSubject)).hasValueSatisfying(brandUser ->
				assertThat(brandUser.getRoles()).containsExactly(UserRole.ADVERTISER_USER));
		assertThat(events.stream(ClientBrandRegisteredEvent.class)).singleElement()
				.satisfies(event -> assertThat(event.agencyOrgId()).isEqualTo(agency.organizationId()))
				.satisfies(event -> assertThat(event.organizationId()).isEqualTo(brandId));

		mvc.perform(get(CLIENTS).header(HttpHeaders.AUTHORIZATION, bearer(agency.subject())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].id").value(brandId.toString()))
				.andExpect(jsonPath("$.content[0].approval").value("PENDING"));
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(brandSubject)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.approval").value("PENDING"));
	}

	@Test
	void invalidDataComesBackFieldByFieldAndCreatesNoIdentity() throws Exception {
		Account agency = agency(Set.of(UserRole.AGENCY_ADMIN), organization -> {
		});
		String takenNif = validTaxNumber();
		client(agency.organizationId(), "Marca Antiga", takenNif);

		register(agency.subject(), """
				{"name":"","nif":"","email":"sem-arroba","managerPhone":"12"}""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.name").value("Indique o nome da marca."))
				.andExpect(jsonPath("$.fields.nif").value("Indique o NIF."))
				.andExpect(jsonPath("$.fields.email").value("E-mail inválido."))
				.andExpect(jsonPath("$.fields.managerPhone").value("Telefone inválido."));
		register(agency.subject(), body("123456780", "nova." + suffix() + "@exemplo.pt"))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.fields.nif").value("NIF inválido: confira os algarismos."));
		register(agency.subject(), body(takenNif, agency.subject() + "@exemplo.pt"))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.fields.nif").value("Esta marca já é cliente da sua empresa."))
				.andExpect(jsonPath("$.fields.email").value("Já existe uma conta com este e-mail."));
		register(agency.subject(), """
				{"name":"Marca","nif":"%s","email":"nova.%s@exemplo.pt","postalCode":"1100-048"}""".formatted(validTaxNumber(), suffix()))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.fields.address").value("Indique a morada completa: rua, código postal, distrito e concelho."));
		verify(keycloak, never()).createUser(any(KeycloakUserRepresentation.class));

		Account otherAgency = agency(Set.of(UserRole.AGENCY_ADMIN), organization -> {
		});
		when(keycloak.createUser(any(KeycloakUserRepresentation.class))).thenReturn(UUID.randomUUID().toString());
		register(otherAgency.subject(), body(takenNif, "nova." + suffix() + "@exemplo.pt"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.managerName").value("Marca"));
	}

	@Test
	void eachAgencySeesItsOwnBrandsWithSearchFilterAndPages() throws Exception {
		Account agency = agency(Set.of(UserRole.AGENCY_ADMIN), organization -> {
		});
		UUID approved = client(agency.organizationId(), "Bebidas Norte", validTaxNumber());
		UUID reviewer = users.findAuthenticatedBySubject(person(Set.of(UserRole.PLATFORM_OPS), user -> {
		})).orElseThrow().getId();
		transactions.executeWithoutResult(status -> organizations.findById(approved).orElseThrow().approve(reviewer));
		client(agency.organizationId(), "Alfa Sul", validTaxNumber());
		Account otherAgency = agency(Set.of(UserRole.AGENCY_ADMIN), organization -> {
		});
		client(otherAgency.organizationId(), "Bebidas de Outra", validTaxNumber());
		String token = bearer(agency.subject());

		mvc.perform(get(CLIENTS).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.content[*].name", contains("Alfa Sul", "Bebidas Norte")));
		mvc.perform(get(CLIENTS).param("approval", "APPROVED").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].id").value(approved.toString()));
		mvc.perform(get(CLIENTS).param("q", "bebidas").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.content[*].name", contains("Bebidas Norte")));
		mvc.perform(get(CLIENTS).param("size", "1").param("page", "1").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.content[*].name", contains("Bebidas Norte")));
		mvc.perform(get(CLIENTS).param("size", "101").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isBadRequest());
	}

	@Test
	void correctionKeepsTaxNumberAndEmailAndOnlyTouchesOwnBrands() throws Exception {
		Account agency = agency(Set.of(UserRole.AGENCY_ADMIN), organization -> {
		});
		String nif = validTaxNumber();
		UUID brand = client(agency.organizationId(), "Marca Velha", nif);
		String email = jdbc.queryForObject("SELECT email FROM organization WHERE id = ?", String.class, brand);
		String token = bearer(agency.subject());

		update(token, brand, """
				{"name":"Marca Nova","nif":"%s","email":"%s","address":"Rua do Ouro, 2","postalCode":"1100-060","district":"Lisboa",
				"municipality":"Lisboa","managerName":"Rui Contacto","managerPhone":"+351 912 000 111"}""".formatted(nif, email))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Marca Nova"))
				.andExpect(jsonPath("$.address").value("Rua do Ouro, 2"))
				.andExpect(jsonPath("$.managerName").value("Rui Contacto"))
				.andExpect(jsonPath("$.approval").value("PENDING"));
		update(token, brand, body(validTaxNumber(), "outro." + suffix() + "@exemplo.pt"))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.fields.nif").value("O NIF da marca não se altera. Registe outra marca se o NIF estiver errado."))
				.andExpect(jsonPath("$.fields.email").value("O e-mail da marca não se altera: é o acesso do utilizador da marca."));

		Account otherAgency = agency(Set.of(UserRole.AGENCY_ADMIN), organization -> {
		});
		update(bearer(otherAgency.subject()), brand, body(nif, email))
				.andExpect(status().isNotFound());
		update(token, UUID.randomUUID(), body(nif, email))
				.andExpect(status().isNotFound());
		assertThat(jdbc.queryForObject("SELECT name FROM organization WHERE id = ?", String.class, brand)).isEqualTo("Marca Nova");
	}

	@Test
	void onlyTheAgencyReachesTheseRoutes() throws Exception {
		Account fleet = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER), organization -> {
		});
		Account blocked = agency(Set.of(UserRole.AGENCY_ADMIN), organization -> {
		}, user -> user.block("Teste"));
		Account directBrand = agency(Set.of(UserRole.AGENCY_ADMIN), Organization::markAsDirectBrand);
		String brandUser = person(Set.of(UserRole.ADVERTISER_USER), user -> {
		});

		mvc.perform(get(CLIENTS)).andExpect(status().isUnauthorized());
		mvc.perform(get(CLIENTS).header(HttpHeaders.AUTHORIZATION, bearer(fleet.subject()))).andExpect(status().isForbidden());
		mvc.perform(get(CLIENTS).header(HttpHeaders.AUTHORIZATION, bearer(brandUser))).andExpect(status().isForbidden());
		register(fleet.subject(), body(validTaxNumber(), "nova." + suffix() + "@exemplo.pt")).andExpect(status().isForbidden());
		register(blocked.subject(), body(validTaxNumber(), "nova." + suffix() + "@exemplo.pt"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("account_blocked"));
		register(directBrand.subject(), body(validTaxNumber(), "nova." + suffix() + "@exemplo.pt"))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"));
		verify(keycloak, never()).createUser(any(KeycloakUserRepresentation.class));
	}

	private ResultActions register(String subject, String json) throws Exception {
		return mvc.perform(post(CLIENTS).header(HttpHeaders.AUTHORIZATION, bearer(subject)).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private ResultActions update(String token, UUID clientId, String json) throws Exception {
		return mvc.perform(put(CLIENTS + "/{id}", clientId).header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private static String body(String nif, String email) {
		return """
				{"name":"Marca","nif":"%s","email":"%s"}""".formatted(nif, email);
	}

	private UUID client(UUID agencyOrgId, String name, String nif) {
		return transactions.execute(status -> organizations.saveAndFlush(Organization.registerAdvertiser(agencyOrgId, name, TaxNumber.of(nif),
				EmailAddress.of("marca." + suffix() + "@exemplo.pt"))).getId());
	}

	private Account agency(Set<UserRole> roles, Consumer<Organization> organizationState) {
		return agency(roles, organizationState, user -> {
		});
	}

	private Account agency(Set<UserRole> roles, Consumer<Organization> organizationState, Consumer<User> userState) {
		return account(OrganizationType.AGENCY, roles, organizationState, userState);
	}

	private Account account(OrganizationType type, Set<UserRole> roles, Consumer<Organization> organizationState) {
		return account(type, roles, organizationState, user -> {
		});
	}

	private Account account(OrganizationType type, Set<UserRole> roles, Consumer<Organization> organizationState, Consumer<User> userState) {
		String subject = UUID.randomUUID().toString();
		UUID organizationId = transactions.execute(status -> {
			Organization organization = Organization.register(type, "Empresa de teste " + suffix(), TaxNumber.of(validTaxNumber()),
					EmailAddress.of("empresa." + suffix() + "@exemplo.pt"));
			organizationState.accept(organization);
			return organizations.saveAndFlush(organization).getId();
		});
		transactions.executeWithoutResult(status -> {
			User user = new User(organizationId, "Pessoa de teste", EmailAddress.of(subject + "@exemplo.pt"), roles);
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

package com.br.backend.viamedia.identity;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.enums.UserStatus;
import com.br.backend.viamedia.identity.service.CompanyMemberService;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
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
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes das pessoas da minha empresa (T-01.06): o convite liga a pessoa à mesma empresa e envia o link do Keycloak,
 * cada administrador só convida os níveis de acesso da sua empresa, a desativação corta o acesso, ninguém desativa a
 * si próprio, o último administrador nem uma pessoa de outra empresa, e só o administrador da agência e o gestor da
 * frota chegam a estas rotas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class CompanyMemberTests extends SecurityTestSupport {

	private static final String MEMBERS = "/api/v1/organizations/current/members";

	@Autowired
	MockMvc mvc;

	@Autowired
	CompanyMemberService companyMembers;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void invitedPersonJoinsTheSameCompanyAndReceivesTheActivationLink() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		String subject = UUID.randomUUID().toString();
		String email = "convidada." + suffix() + "@exemplo.pt";
		when(keycloak.createUser(any(KeycloakUserRepresentation.class))).thenReturn(subject);
		invite(agency.subject(), email, "AGENCY_USER")
				.andExpect(status().isCreated())
				.andExpect(header().exists(HttpHeaders.LOCATION))
				.andExpect(jsonPath("$.id").exists());
		verify(keycloak).sendActionsEmail(subject, List.of(KeycloakRequiredAction.VERIFY_EMAIL, KeycloakRequiredAction.UPDATE_PASSWORD));
		assertThat(users.findAuthenticatedBySubject(subject)).hasValueSatisfying(invited -> {
			assertThat(invited.getOrganizationId()).isEqualTo(agency.organizationId());
			assertThat(invited.getRoles()).containsExactly(UserRole.AGENCY_USER);
		});
		mvc.perform(get(MEMBERS).header(HttpHeaders.AUTHORIZATION, bearer(agency.subject())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[*].email", containsInAnyOrder(agency.subject() + "@exemplo.pt", email)))
				.andExpect(jsonPath("$[?(@.email == '" + email + "')].roles[0]").value("AGENCY_USER"))
				.andExpect(jsonPath("$[?(@.email == '" + email + "')].status").value("ACTIVE"))
				.andExpect(jsonPath("$[0].createdAt").exists());
		invite(agency.subject(), email.toUpperCase(), "AGENCY_ADMIN")
				.andExpect(status().isConflict());
	}

	@Test
	void eachAdministratorInvitesOnlyTheRolesOfItsCompany() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		Account fleet = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		invite(agency.subject(), "gestor." + suffix() + "@exemplo.pt", "FLEET_MANAGER").andExpect(status().isUnprocessableContent());
		invite(fleet.subject(), "agencia." + suffix() + "@exemplo.pt", "AGENCY_USER").andExpect(status().isUnprocessableContent());
		invite(fleet.subject(), "plataforma." + suffix() + "@exemplo.pt", "PLATFORM_ADMIN").andExpect(status().isUnprocessableContent());
		verify(keycloak, never()).createUser(any(KeycloakUserRepresentation.class));
		String subject = UUID.randomUUID().toString();
		when(keycloak.createUser(any(KeycloakUserRepresentation.class))).thenReturn(subject);
		invite(fleet.subject(), "gestor." + suffix() + "@exemplo.pt", "FLEET_MANAGER").andExpect(status().isCreated());
		assertThat(users.findAuthenticatedBySubject(subject)).hasValueSatisfying(invited ->
				assertThat(invited.getOrganizationId()).isEqualTo(fleet.organizationId()));
	}

	@Test
	void listShowsOnlyThePeopleOfMyCompany() throws Exception {
		Account fleet = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		member(fleet.organizationId(), Set.of(UserRole.FLEET_DRIVER), user -> {
		});
		member(fleet.organizationId(), Set.of(UserRole.FLEET_MANAGER), User::close);
		account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		mvc.perform(get(MEMBERS).header(HttpHeaders.AUTHORIZATION, bearer(fleet.subject())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].email").value(fleet.subject() + "@exemplo.pt"))
				.andExpect(jsonPath("$[0].roles[0]").value("FLEET_MANAGER"));
	}

	@Test
	void deactivationCutsAccessImmediately() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		Member colleague = member(agency.organizationId(), Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		deactivate(agency.subject(), colleague.id()).andExpect(status().isNoContent());
		verify(keycloak).setEnabled(colleague.subject(), false);
		verify(keycloak).logout(colleague.subject());
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(colleague.subject())))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("account_suspended"));
		mvc.perform(get(MEMBERS).header(HttpHeaders.AUTHORIZATION, bearer(agency.subject())))
				.andExpect(jsonPath("$[?(@.id == '" + colleague.id() + "')].status").value("SUSPENDED"));
		deactivate(agency.subject(), colleague.id()).andExpect(status().isUnprocessableContent());
	}

	@Test
	void nobodyDeactivatesThemselvesNorSomeoneOfAnotherCompany() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		Account otherAgency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		Member driver = member(agency.organizationId(), Set.of(UserRole.FLEET_DRIVER), user -> {
		});
		deactivate(agency.subject(), agency.userId()).andExpect(status().isUnprocessableContent());
		deactivate(agency.subject(), otherAgency.userId()).andExpect(status().isNotFound());
		deactivate(agency.subject(), driver.id()).andExpect(status().isNotFound());
		deactivate(agency.subject(), UUID.randomUUID()).andExpect(status().isNotFound());
		verify(keycloak, never()).setEnabled(anyString(), anyBoolean());
	}

	@Test
	void theLastAdministratorCannotBeDeactivated() {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		AuthenticatedUser colleague = new AuthenticatedUser(UUID.randomUUID(), agency.organizationId(), UUID.randomUUID().toString(), "colega@exemplo.pt",
				UserStatus.ACTIVE, Set.of(UserRole.AGENCY_ADMIN), false, Set.of("pwd"), Instant.now());
		assertThatThrownBy(() -> companyMembers.deactivate(agency.userId(), colleague))
				.isInstanceOf(DomainRuleViolationException.class)
				.hasMessage("Não pode desativar o último administrador da empresa.");
		assertThat(users.getRequired(agency.userId()).getStatus()).isEqualTo(UserStatus.ACTIVE);
	}

	@Test
	void onlyCompanyAdministratorsReachTheseRoutes() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_USER), user -> {
		});
		Account blocked = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN), user -> user.block("Teste"));
		Account withSecondFactor = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER), User::enableMfa);
		mvc.perform(get(MEMBERS)).andExpect(status().isUnauthorized());
		mvc.perform(get(MEMBERS).header(HttpHeaders.AUTHORIZATION, bearer(agency.subject()))).andExpect(status().isForbidden());
		invite(agency.subject(), "nova." + suffix() + "@exemplo.pt", "AGENCY_USER").andExpect(status().isForbidden());
		deactivate(agency.subject(), blocked.userId()).andExpect(status().isForbidden());
		invite(blocked.subject(), "nova." + suffix() + "@exemplo.pt", "AGENCY_USER")
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("account_blocked"));
		mvc.perform(get(MEMBERS).header(HttpHeaders.AUTHORIZATION, bearer(withSecondFactor.subject())))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("mfa_required"));
		mvc.perform(get(MEMBERS).header(HttpHeaders.AUTHORIZATION, bearer(withSecondFactor.subject(), withSecondFactor())))
				.andExpect(status().isOk());
		verify(keycloak, never()).createUser(any(KeycloakUserRepresentation.class));
	}

	private ResultActions invite(String subject, String email, String role) throws Exception {
		return mvc.perform(post(MEMBERS).header(HttpHeaders.AUTHORIZATION, bearer(subject)).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Pessoa convidada","email":"%s","role":"%s"}""".formatted(email, role)));
	}

	private ResultActions deactivate(String subject, UUID memberId) throws Exception {
		return mvc.perform(post(MEMBERS + "/{id}/deactivate", memberId).header(HttpHeaders.AUTHORIZATION, bearer(subject)));
	}

	private Account account(OrganizationType type, Set<UserRole> roles, Consumer<User> state) {
		UUID organizationId = transactions.execute(status -> organizations.saveAndFlush(Organization.register(type, "Empresa de teste " + suffix(),
				TaxNumber.of(validTaxNumber()), EmailAddress.of("empresa." + suffix() + "@exemplo.pt"))).getId());
		Member holder = member(organizationId, roles, state);
		return new Account(organizationId, holder.id(), holder.subject());
	}

	private Member member(UUID organizationId, Set<UserRole> roles, Consumer<User> state) {
		String subject = UUID.randomUUID().toString();
		UUID id = transactions.execute(status -> {
			User user = new User(organizationId, "Pessoa de teste", EmailAddress.of(subject + "@exemplo.pt"), roles);
			user.linkIdentity(subject);
			users.saveAndFlush(user);
			state.accept(user);
			return users.saveAndFlush(user).getId();
		});
		return new Member(id, subject);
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

	private record Account(UUID organizationId, UUID userId, String subject) {
	}

	private record Member(UUID id, String subject) {
	}

}

package com.br.backend.viamedia.campaign;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.UnaryOperator;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CampaignListTests extends SecurityTestSupport {

	private static final LocalDate JANUARY = LocalDate.of(2027, 1, 1);

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void agencySeesOnlyItsOwnCampaignsNewestFirstAndPaged() throws Exception {
		Agency agency = agency();
		Agency other = agency();
		UUID oldest = campaign(agency, agency.advertiserId(), "Marca Cliente", "Campanha de inverno", "DRAFT", JANUARY, 1);
		UUID middle = campaign(agency, agency.advertiserId(), "Marca Cliente", "Campanha de primavera", "OPEN", JANUARY.plusMonths(3), 2);
		UUID newest = campaign(agency, agency.advertiserId(), "Marca Cliente", "Campanha de verão", "ACTIVE", JANUARY.plusMonths(6), 3);
		campaign(other, other.advertiserId(), "Marca Cliente", "Campanha alheia", "OPEN", JANUARY, 4);
		jdbc.update("UPDATE campaign SET vehicles_required = 30, vehicles_confirmed = 12 WHERE id = ?", newest);

		list(agency, request -> request.param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(2))
				.andExpect(jsonPath("$.content[*].id").value(contains(newest.toString(), middle.toString())))
				.andExpect(jsonPath("$.content[0].advertiserOrgId").value(agency.advertiserId().toString()))
				.andExpect(jsonPath("$.content[0].advertiserName").value("Marca Cliente"))
				.andExpect(jsonPath("$.content[0].title").value("Campanha de verão"))
				.andExpect(jsonPath("$.content[0].startsOn").value(JANUARY.plusMonths(6).toString()))
				.andExpect(jsonPath("$.content[0].endsOn").value(JANUARY.plusMonths(6).plusDays(30).toString()))
				.andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
				.andExpect(jsonPath("$.content[0].vehiclesRequired").value(30))
				.andExpect(jsonPath("$.content[0].vehiclesConfirmed").value(12));
		list(agency, request -> request.param("size", "2").param("page", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].id").value(contains(oldest.toString())));
	}

	@Test
	void filtersByStatusBrandPeriodAndText() throws Exception {
		Agency agency = agency();
		UUID secondBrand = advertiser(agency.organizationId(), "Outra Marca");
		UUID draft = campaign(agency, agency.advertiserId(), "Marca Cliente", "Lançamento 50% off", "DRAFT", JANUARY, 1);
		UUID open = campaign(agency, agency.advertiserId(), "Marca Cliente", "Campanha de primavera", "OPEN", JANUARY.plusMonths(3), 2);
		UUID filled = campaign(agency, secondBrand, "Outra Marca", "Campanha de verão", "FILLED", JANUARY.plusMonths(6), 3);
		UUID cancelled = campaign(agency, secondBrand, "Outra Marca", "Campanha cancelada", "CANCELLED", JANUARY.plusMonths(9), 4);

		list(agency, request -> request.param("status", "OPEN", "FILLED"))
				.andExpect(jsonPath("$.content[*].id").value(contains(filled.toString(), open.toString())));
		list(agency, request -> request.param("status", "CANCELLED"))
				.andExpect(jsonPath("$.content[*].id").value(contains(cancelled.toString())));
		list(agency, request -> request.param("advertiserOrgId", secondBrand.toString()))
				.andExpect(jsonPath("$.content[*].id").value(contains(cancelled.toString(), filled.toString())));
		list(agency, request -> request.param("from", JANUARY.plusMonths(3).plusDays(10).toString()).param("to", JANUARY.plusMonths(6).toString()))
				.andExpect(jsonPath("$.content[*].id").value(contains(filled.toString(), open.toString())));
		list(agency, request -> request.param("q", "outra"))
				.andExpect(jsonPath("$.content[*].id").value(contains(cancelled.toString(), filled.toString())));
		list(agency, request -> request.param("q", "50%"))
				.andExpect(jsonPath("$.content[*].id").value(contains(draft.toString())));
		list(agency, request -> request.param("q", "%"))
				.andExpect(jsonPath("$.content[*].id").value(contains(draft.toString())));
		list(agency, request -> request.param("status", "DRAFT").param("q", "primavera"))
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.content", hasSize(0)));
	}

	@Test
	void invalidFiltersAreRefused() throws Exception {
		Agency agency = agency();

		list(agency, request -> request.param("from", "2027-03-01").param("to", "2027-02-01"))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.fields.to").value("O fim do período tem de ser depois do início."));
		list(agency, request -> request.param("size", "101").param("page", "-1"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.size").value("Peça no máximo 100 campanhas por página."))
				.andExpect(jsonPath("$.fields.page").value("A página não pode ser negativa."));
		list(agency, request -> request.param("status", "UNKNOWN")).andExpect(status().isBadRequest());
	}

	@Test
	void onlyAgencyPeopleListCampaigns() throws Exception {
		String fleet = bearer(person(Set.of(UserRole.FLEET_MANAGER), user -> {
		}));
		String brand = bearer(person(Set.of(UserRole.ADVERTISER_USER), user -> {
		}));

		mvc.perform(get("/api/v1/campaigns").header(HttpHeaders.AUTHORIZATION, fleet)).andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/campaigns").header(HttpHeaders.AUTHORIZATION, brand)).andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/campaigns")).andExpect(status().isUnauthorized());
	}

	private ResultActions list(Agency agency, UnaryOperator<MockHttpServletRequestBuilder> params) throws Exception {
		return mvc.perform(params.apply(get("/api/v1/campaigns").header(HttpHeaders.AUTHORIZATION, bearer(agency.subject()))));
	}

	private UUID campaign(Agency agency, UUID advertiserId, String advertiserName, String title, String status, LocalDate startsOn, int order) {
		UUID id = CampaignTestData.campaign(jdbc, agency.organizationId(), status, startsOn.plusDays(30));
		Instant createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS).minus(10 - order, ChronoUnit.MINUTES);
		jdbc.update("UPDATE campaign SET advertiser_org_id = ?, advertiser_name = ?, title = ?, created_at = ?, payment_date = ?, installation_date = ? "
						+ "WHERE id = ?", advertiserId, advertiserName, title, Timestamp.from(createdAt), Date.valueOf(startsOn), Date.valueOf(startsOn), id);
		return id;
	}

	private Agency agency() {
		String subject = UUID.randomUUID().toString();
		return transactions.execute(status -> {
			Organization agency = organizations.saveAndFlush(Organization.register(OrganizationType.AGENCY, "Agência " + suffix(),
					TaxNumber.of(validTaxNumber("5")), EmailAddress.of("agencia." + suffix() + "@exemplo.pt")));
			User user = new User(agency.getId(), "Utilizador da agência", EmailAddress.of(subject + "@exemplo.pt"), Set.of(UserRole.AGENCY_USER));
			user.linkIdentity(subject);
			users.saveAndFlush(user);
			Organization advertiser = organizations.saveAndFlush(Organization.registerAdvertiser(agency.getId(), "Marca Cliente",
					TaxNumber.of(validTaxNumber("5")), EmailAddress.of("marca." + suffix() + "@exemplo.pt")));
			return new Agency(agency.getId(), advertiser.getId(), subject);
		});
	}

	private UUID advertiser(UUID agencyId, String name) {
		return transactions.execute(status -> organizations.saveAndFlush(Organization.registerAdvertiser(agencyId, name, TaxNumber.of(validTaxNumber("5")),
				EmailAddress.of("marca." + suffix() + "@exemplo.pt"))).getId());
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

	private record Agency(UUID organizationId, UUID advertiserId, String subject) {
	}

}

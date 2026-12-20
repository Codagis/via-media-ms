package com.br.backend.viamedia.campaign;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.ServicePackage;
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

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes do painel geral da empresa de publicidade (T-02.08): taxa de no-show, tempo médio de preenchimento, carros a
 * rodar e km só das campanhas da própria empresa; campanhas que precisam de atenção (vagas, sem resposta, incidentes);
 * km a zero sem a função Quilómetros no plano; só a agência chega à rota.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 20/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class AgencyOverviewTests extends SecurityTestSupport {

	private static final String OVERVIEW = "/api/v1/agency/overview";

	private static final UUID BASIC_PLAN = UUID.fromString("01930000-0000-7000-8000-000000000101");

	private static final UUID PROFESSIONAL_PLAN = UUID.fromString("01930000-0000-7000-8000-000000000102");

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void showsTheNumbersOfTheAgencyCampaignsAndTheOnesThatNeedAttention() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN);
		UUID running = campaign(agency.organizationId(), "ACTIVE", 3, "Campanha a rodar", 10);
		UUID rolling = participation(running, "ACTIVE", "120.40");
		participation(running, "ACTIVE", "80.00");
		participation(running, "NO_SHOW", "0");
		filledAfterHours(running, 48);
		incident(rolling, agency.userId(), "OPEN");
		UUID open = campaign(agency.organizationId(), "OPEN", 2, "Campanha aberta", 30);
		participation(open, "AWAITING_CONFIRMATION", "0");
		UUID finished = campaign(agency.organizationId(), "COMPLETED", 5, "Campanha concluída", -60);
		participation(finished, "COMPLETED", "0");
		filledAfterHours(finished, 24);
		Agency other = agency(PROFESSIONAL_PLAN);
		UUID foreign = campaign(other.organizationId(), "ACTIVE", 4, "Campanha de outra agência", 10);
		participation(foreign, "NO_SHOW", "0");
		participation(foreign, "ACTIVE", "500.00");

		mvc.perform(get(OVERVIEW).header(HttpHeaders.AUTHORIZATION, bearer(agency.subject())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.noShowRate").value(25.0))
				.andExpect(jsonPath("$.avgFillHours").value(36))
				.andExpect(jsonPath("$.activeVehicles").value(2))
				.andExpect(jsonPath("$.kmTotal").value(200))
				.andExpect(jsonPath("$.kmTracking").value(true))
				.andExpect(jsonPath("$.attention", hasSize(2)))
				.andExpect(jsonPath("$.attention[0].id").value(running.toString()))
				.andExpect(jsonPath("$.attention[0].title").value("Campanha a rodar"))
				.andExpect(jsonPath("$.attention[0].status").value("ACTIVE"))
				.andExpect(jsonPath("$.attention[0].openSlots").value(1))
				.andExpect(jsonPath("$.attention[0].unanswered").value(0))
				.andExpect(jsonPath("$.attention[0].openIncidents").value(1))
				.andExpect(jsonPath("$.attention[1].id").value(open.toString()))
				.andExpect(jsonPath("$.attention[1].openSlots").value(1))
				.andExpect(jsonPath("$.attention[1].unanswered").value(1))
				.andExpect(jsonPath("$.attention[1].openIncidents").value(0));
	}

	@Test
	void hidesKilometersWithoutTheFeatureAndStartsEmpty() throws Exception {
		Agency empty = agency(BASIC_PLAN);

		mvc.perform(get(OVERVIEW).header(HttpHeaders.AUTHORIZATION, bearer(empty.subject())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.noShowRate").value(0.0))
				.andExpect(jsonPath("$.avgFillHours").value(nullValue()))
				.andExpect(jsonPath("$.activeVehicles").value(0))
				.andExpect(jsonPath("$.kmTotal").value(0))
				.andExpect(jsonPath("$.kmTracking").value(false))
				.andExpect(jsonPath("$.attention", hasSize(0)));

		UUID full = campaign(empty.organizationId(), "ACTIVE", 1, "Campanha completa", 10);
		participation(full, "ACTIVE", "300.00");

		mvc.perform(get(OVERVIEW).header(HttpHeaders.AUTHORIZATION, bearer(empty.subject())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.activeVehicles").value(1))
				.andExpect(jsonPath("$.kmTotal").value(0))
				.andExpect(jsonPath("$.attention", hasSize(0)));
	}

	@Test
	void onlyTheAgencyReachesTheOverview() throws Exception {
		String fleetManager = bearer(person(Set.of(UserRole.FLEET_MANAGER), user -> {
		}));

		mvc.perform(get(OVERVIEW)).andExpect(status().isUnauthorized());
		mvc.perform(get(OVERVIEW).header(HttpHeaders.AUTHORIZATION, fleetManager))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("forbidden"));
	}

	private UUID campaign(UUID agencyId, String status, int vehicles, String title, int startsInDays) {
		UUID id = CampaignTestData.campaign(jdbc, agencyId, status, LocalDate.now().plusDays(startsInDays + 30L));
		jdbc.update("UPDATE campaign SET vehicles_required = ?, title = ? WHERE id = ?", vehicles, title, id);
		return id;
	}

	private void filledAfterHours(UUID campaign, int hours) {
		jdbc.update("UPDATE campaign SET published_at = now() - interval '200 hours', filled_at = now() - interval '200 hours' + make_interval(hours => ?) "
				+ "WHERE id = ?", hours, campaign);
	}

	private UUID participation(UUID campaign, String status, String km) {
		UUID participation = CampaignTestData.participation(jdbc, campaign, fleet(), null, status);
		jdbc.update("UPDATE campaign_vehicle SET km_total = CAST(? AS numeric) WHERE id = ?", km, participation);
		if (Set.of("ACTIVE", "COMPLETED").contains(status)) {
			jdbc.update("UPDATE campaign_vehicle SET installed_at = now() WHERE id = ?", participation);
		}
		return participation;
	}

	private void incident(UUID participation, UUID reporter, String status) {
		jdbc.update("INSERT INTO incident (id, campaign_vehicle_id, reporter_id, type, description, status) VALUES (?, ?, ?, 'BREAKDOWN', 'Avaria', ?)",
				UUID.randomUUID(), participation, reporter, status);
	}

	private UUID fleet() {
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO organization (id, type, name, nif, email, approval) VALUES (?, 'FLEET', ?, ?, ?, 'APPROVED')", id, "Frota " + suffix(),
				validTaxNumber("5"), suffix() + "@exemplo.pt");
		return id;
	}

	private Agency agency(UUID planId) {
		String subject = UUID.randomUUID().toString();
		return transactions.execute(status -> {
			Organization agency = Organization.register(OrganizationType.AGENCY, "Agência " + suffix(), TaxNumber.of(validTaxNumber("5")),
					EmailAddress.of("agencia." + suffix() + "@exemplo.pt"));
			agency.subscribe(planId, ServicePackage.WITH_PAYMENTS, false);
			UUID organizationId = organizations.saveAndFlush(agency).getId();
			User user = new User(organizationId, "Gestora da agência", EmailAddress.of(subject + "@exemplo.pt"), Set.of(UserRole.AGENCY_USER));
			user.linkIdentity(subject);
			return new Agency(organizationId, users.saveAndFlush(user).getId(), subject);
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

	private record Agency(UUID organizationId, UUID userId, String subject) {
	}

}

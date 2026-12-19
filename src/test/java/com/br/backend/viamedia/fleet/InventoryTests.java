package com.br.backend.viamedia.fleet;

import com.br.backend.viamedia.identity.enums.UserRole;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes do inventário potencial (T-02.07): só contam carros ativos de contas aprovadas, um carro conta em cada
 * categoria, os filtros funcionam, nunca há matrículas na resposta, os km por zona somam as participações com km e só a
 * agência chega a estas rotas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class InventoryTests extends SecurityTestSupport {

	private static final String INVENTORY = "/api/v1/inventory";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void countsOnlyActiveCarsOfApprovedAccountsPerCategoryWithoutPlates() throws Exception {
		String district = "Distrito " + suffix();
		UUID approvedFleet = organization("FLEET", "APPROVED");
		UUID pendingFleet = organization("FLEET", "PENDING");
		vehicle(approvedFleet, district, "Sintra", "ACTIVE", "STANDARD", "GREEN");
		vehicle(approvedFleet, district, "Sintra", "ACTIVE", "STANDARD");
		vehicle(approvedFleet, district, "Cascais", "ACTIVE", "PREMIUM");
		vehicle(approvedFleet, district, "Sintra", "PENDING_DOCS", "STANDARD");
		vehicle(approvedFleet, district, "Sintra", "SUSPENDED", "STANDARD");
		vehicle(pendingFleet, district, "Sintra", "ACTIVE", "STANDARD");
		String agency = bearer(person(Set.of(UserRole.AGENCY_USER), user -> {
		}));

		String body = mvc.perform(get(INVENTORY).param("district", district).header(HttpHeaders.AUTHORIZATION, agency))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(3)))
				.andExpect(jsonPath("$[0].municipality").value("Cascais"))
				.andExpect(jsonPath("$[0].category").value("PREMIUM"))
				.andExpect(jsonPath("$[0].count").value(1))
				.andExpect(jsonPath("$[1].municipality").value("Sintra"))
				.andExpect(jsonPath("$[1].category").value("GREEN"))
				.andExpect(jsonPath("$[1].count").value(1))
				.andExpect(jsonPath("$[2].district").value(district))
				.andExpect(jsonPath("$[2].category").value("STANDARD"))
				.andExpect(jsonPath("$[2].count").value(2))
				.andReturn().getResponse().getContentAsString();
		assertThat(body).doesNotContain("plate").doesNotContain("-00-");

		mvc.perform(get(INVENTORY).param("district", district).param("category", "STANDARD").header(HttpHeaders.AUTHORIZATION, agency))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].count").value(2));
	}

	@Test
	void kmByZoneSumsParticipationsWithKmByOriginOfTheCar() throws Exception {
		String district = "Distrito " + suffix();
		UUID agencyOrg = organization("AGENCY", "APPROVED");
		UUID campaign = CampaignTestData.campaign(jdbc, agencyOrg, "COMPLETED", LocalDate.now().minusDays(10));
		UUID first = participationIn(campaign, district);
		UUID second = participationIn(campaign, district);
		UUID withoutKm = participationIn(campaign, district);
		km(first, LocalDate.now().minusDays(20), "100.50");
		km(first, LocalDate.now().minusDays(19), "50.00");
		km(second, LocalDate.now().minusDays(20), "49.50");
		km(withoutKm, LocalDate.now().minusDays(20), "0");
		String agency = bearer(person(Set.of(UserRole.AGENCY_ADMIN), user -> {
		}));

		String body = mvc.perform(get(INVENTORY + "/km-average").header(HttpHeaders.AUTHORIZATION, agency))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.district == '" + district + "')]", hasSize(1)))
				.andExpect(jsonPath("$[?(@.district == '" + district + "')].municipality").value("Odivelas"))
				.andExpect(jsonPath("$[?(@.district == '" + district + "')].category").value("STANDARD"))
				.andExpect(jsonPath("$[?(@.district == '" + district + "')].km").value(200.0))
				.andExpect(jsonPath("$[?(@.district == '" + district + "')].participations").value(2))
				.andReturn().getResponse().getContentAsString();
		assertThat(body).doesNotContain("plate");
	}

	@Test
	void onlyTheAgencyReachesTheInventoryAndBadFiltersAreRejected() throws Exception {
		String fleetManager = bearer(person(Set.of(UserRole.FLEET_MANAGER), user -> {
		}));
		String agency = bearer(person(Set.of(UserRole.AGENCY_USER), user -> {
		}));

		mvc.perform(get(INVENTORY)).andExpect(status().isUnauthorized());
		mvc.perform(get(INVENTORY).header(HttpHeaders.AUTHORIZATION, fleetManager))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("forbidden"));
		mvc.perform(get(INVENTORY + "/km-average").header(HttpHeaders.AUTHORIZATION, fleetManager))
				.andExpect(status().isForbidden());
		mvc.perform(get(INVENTORY).param("category", "BLACK").header(HttpHeaders.AUTHORIZATION, agency))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"));
	}

	private UUID organization(String type, String approval) {
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO organization (id, type, name, nif, email, approval) VALUES (?, ?, ?, ?, ?, ?)", id, type, "Conta " + suffix(),
				String.format("%09d", ThreadLocalRandom.current().nextInt(1_000_000_000)), suffix() + "@exemplo.pt", approval);
		return id;
	}

	private void vehicle(UUID owner, String district, String municipality, String status, String... categories) {
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO vehicle (id, owner_org_id, plate, brand, model, manufacture_year, body_type, district, municipality, status) "
				+ "VALUES (?, ?, ?, 'Toyota', 'Corolla', 2022, 'SEDAN', ?, ?, ?)", id, owner, plate(), district, municipality, status);
		for (String category : categories) {
			jdbc.update("INSERT INTO vehicle_category (vehicle_id, category) VALUES (?, ?)", id, category);
		}
	}

	private UUID participationIn(UUID campaign, String district) {
		UUID participation = CampaignTestData.participation(jdbc, campaign, organization("FLEET", "APPROVED"), null, "COMPLETED");
		jdbc.update("UPDATE vehicle SET district = ?, municipality = 'Odivelas' WHERE id = (SELECT vehicle_id FROM campaign_vehicle WHERE id = ?)", district,
				participation);
		return participation;
	}

	private void km(UUID participation, LocalDate day, String km) {
		jdbc.update("INSERT INTO campaign_vehicle_km_daily (id, campaign_vehicle_id, day, km) VALUES (?, ?, ?, CAST(? AS numeric))", UUID.randomUUID(),
				participation, java.sql.Date.valueOf(day), km);
	}

	private static String plate() {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		return "" + (char) ('A' + random.nextInt(26)) + (char) ('A' + random.nextInt(26)) + "-00-" + (char) ('A' + random.nextInt(26))
				+ (char) ('A' + random.nextInt(26));
	}

	private static String suffix() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

}

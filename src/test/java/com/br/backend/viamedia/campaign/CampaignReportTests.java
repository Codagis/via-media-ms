package com.br.backend.viamedia.campaign;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.ServicePackage;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.storage.s3.ObjectStorageClient;
import com.br.backend.viamedia.storage.s3.PresignedRequest;
import com.br.backend.viamedia.support.CampaignTestData;
import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CampaignReportTests extends SecurityTestSupport {

	private static final UUID BASIC_PLAN = UUID.fromString("01930000-0000-7000-8000-000000000101");

	private static final UUID PROFESSIONAL_PLAN = UUID.fromString("01930000-0000-7000-8000-000000000102");

	private static final String DRIVER_NAME = "Joana Condutora";

	private static final String DRIVER_EMAIL = "joana.condutora@exemplo.pt";

	private static final String FLEET_NAME = "Frota Rápida TVDE";

	private static final String NOT_READY = "O relatório final só fica disponível quando todos os carros da campanha estiverem concluídos.";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@MockitoBean
	ObjectStorageClient storage;

	@BeforeEach
	void signedLinks() {
		when(storage.presignDownload(anyString(), anyString(), anyString(), any(Duration.class)))
				.thenReturn(new PresignedRequest("https://r2.test/ficheiro-assinado", Map.of(), Instant.now().plusSeconds(300)));
	}

	@Test
	void agencyReportShowsCarsPhotosKmMunicipalitiesNoShowsAndIncidents() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN);
		Finished finished = finishedCampaign(agency);
		jdbc.update("UPDATE organization SET white_label_primary_color = '#112233' WHERE id = ?", agency.organizationId());

		MvcResult result = report(finished.campaign(), bearer(agency.subject()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.campaign.id").value(finished.campaign().toString()))
				.andExpect(jsonPath("$.campaign.status").value("COMPLETED"))
				.andExpect(jsonPath("$.campaign.advertiserName").value("Marca de teste"))
				.andExpect(jsonPath("$.campaign.zones", contains("Nacional")))
				.andExpect(jsonPath("$.campaign.monthlyAmount").value(100))
				.andExpect(jsonPath("$.whiteLabel.primaryColor").value("#112233"))
				.andExpect(jsonPath("$.whiteLabel.logoUrl").value(nullValue()))
				.andExpect(jsonPath("$.kmTracking").value(true))
				.andExpect(jsonPath("$.kmTrackingNotice").value(nullValue()))
				.andExpect(jsonPath("$.slots.contracted").value(4))
				.andExpect(jsonPath("$.slots.installed").value(2))
				.andExpect(jsonPath("$.slots.completed").value(2))
				.andExpect(jsonPath("$.slots.noShows").value(1))
				.andExpect(jsonPath("$.campaignDays").value(31))
				.andExpect(jsonPath("$.kmTotal").value(350.5))
				.andExpect(jsonPath("$.vehicles", hasSize(2)))
				.andExpect(jsonPath("$.vehicles[?(@.plate == '%s')].km", plate(finished.fleetCar())).value(contains(200.0)))
				.andExpect(jsonPath("$.vehicles[?(@.plate == '%s')].photos[*].url", plate(finished.fleetCar())).value(contains("https://r2.test/ficheiro-assinado")))
				.andExpect(jsonPath("$.vehicles[?(@.plate == '%s')].photos[*].angle", plate(finished.fleetCar())).value(contains("FRONT")))
				.andExpect(jsonPath("$.vehicles[?(@.plate == '%s')].photos[*]", plate(finished.independentCar())).value(hasSize(0)))
				.andExpect(jsonPath("$.municipalities", hasSize(2)))
				.andExpect(jsonPath("$.municipalities[0].municipality").value("Lisboa"))
				.andExpect(jsonPath("$.municipalities[0].km").value(250.5))
				.andExpect(jsonPath("$.municipalities[0].vehicles").value(2))
				.andExpect(jsonPath("$.noShows", contains(plate(finished.noShow()))))
				.andExpect(jsonPath("$.incidents", hasSize(1)))
				.andExpect(jsonPath("$.incidents[0].type").value("VINYL_DAMAGE"))
				.andExpect(jsonPath("$.generatedAt").exists())
				.andReturn();
		assertThat(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).doesNotContain(DRIVER_NAME).doesNotContain(DRIVER_EMAIL)
				.doesNotContain(FLEET_NAME).doesNotContain("driver").doesNotContain("byFleet");
	}

	@Test
	void brandVersionHasNoValuesFleetsNorDriversInTheApi() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN);
		Finished finished = finishedCampaign(agency);

		MvcResult result = report(finished.campaign(), bearer(agency.brandSubject()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.campaign.id").value(finished.campaign().toString()))
				.andExpect(jsonPath("$.campaign.monthlyAmount").doesNotExist())
				.andExpect(jsonPath("$.vehicles", hasSize(2)))
				.andExpect(jsonPath("$.kmTotal").value(350.5))
				.andExpect(jsonPath("$.noShows", hasSize(1)))
				.andReturn();
		assertThat(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).doesNotContain(DRIVER_NAME).doesNotContain(DRIVER_EMAIL)
				.doesNotContain(FLEET_NAME).doesNotContain("driver").doesNotContain("byFleet").doesNotContain("monthlyAmount")
				.doesNotContain("amountPerVehicle").doesNotContain("organizationId");
	}

	@Test
	void reportIsNotAvailableWhileACarIsNotCompleted() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN);
		UUID campaign = campaign(agency, "REMOVING", 2);
		UUID completed = vehicle(campaign, participant(), "COMPLETED");
		UUID removed = vehicle(campaign, participant(), "REMOVED");
		jdbc.update("UPDATE campaign_vehicle SET installed_at = now() - interval '30 days' WHERE id IN (?, ?)", completed, removed);

		report(campaign, bearer(agency.subject()))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.detail").value(NOT_READY));
		report(campaign, bearer(agency.brandSubject()))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value(NOT_READY));

		UUID neverInstalled = campaign(agency, "CANCELLED", 1);
		vehicle(neverInstalled, participant(), "RELEASED");
		report(neverInstalled, bearer(agency.subject()))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value(NOT_READY));
	}

	@Test
	void withoutTheKmFeatureTheKilometersAndMunicipalitiesAreHidden() throws Exception {
		Agency agency = agency(BASIC_PLAN);
		Finished finished = finishedCampaign(agency);

		report(finished.campaign(), bearer(agency.brandSubject()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.kmTracking").value(false))
				.andExpect(jsonPath("$.kmTrackingNotice").value("Os quilómetros e os concelhos não estão incluídos no plano da empresa de publicidade."))
				.andExpect(jsonPath("$.kmTotal").value(0))
				.andExpect(jsonPath("$.vehicles[0].km").value(0))
				.andExpect(jsonPath("$.municipalities", hasSize(0)));
	}

	@Test
	void onlyTheOwningAgencyAndItsBrandSeeTheReport() throws Exception {
		Agency owner = agency(PROFESSIONAL_PLAN);
		Agency stranger = agency(PROFESSIONAL_PLAN);
		Finished finished = finishedCampaign(owner);
		String fleet = bearer(person(Set.of(UserRole.FLEET_MANAGER), user -> {
		}));
		String installer = bearer(person(Set.of(UserRole.INSTALLER), user -> {
		}));

		report(finished.campaign(), bearer(stranger.subject())).andExpect(status().isNotFound());
		report(finished.campaign(), bearer(stranger.brandSubject())).andExpect(status().isNotFound());
		report(UUID.randomUUID(), bearer(owner.subject())).andExpect(status().isNotFound());
		report(finished.campaign(), fleet).andExpect(status().isForbidden());
		report(finished.campaign(), installer).andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/campaigns/{id}/report", finished.campaign())).andExpect(status().isUnauthorized());
	}

	private Finished finishedCampaign(Agency agency) {
		UUID campaign = campaign(agency, "COMPLETED", 4);
		UUID fleetCar = vehicle(campaign, participant(OrganizationType.FLEET), "COMPLETED");
		Participant independent = participant();
		UUID independentCar = vehicle(campaign, independent, "COMPLETED");
		UUID noShow = vehicle(campaign, participant(), "NO_SHOW");
		vehicle(campaign, participant(), "RELEASED");
		jdbc.update("UPDATE campaign_vehicle SET installed_at = now() - interval '30 days', removed_at = now() - interval '1 day', km_total = 200 WHERE id = ?",
				fleetCar);
		jdbc.update("UPDATE campaign_vehicle SET installed_at = now() - interval '30 days', removed_at = now() - interval '1 day', km_total = 150.5 WHERE id = ?",
				independentCar);
		municipality(fleetCar, "Lisboa", "150");
		municipality(fleetCar, "Oeiras", "50");
		municipality(independentCar, "Lisboa", "100.5");
		UUID installer = installer();
		photo(fleetCar, "POST_INSTALL", installer);
		photo(fleetCar, "PRE_INSTALL", installer);
		jdbc.update("INSERT INTO incident (id, campaign_vehicle_id, reporter_id, type, description, status, resolved_at) "
						+ "VALUES (?, ?, ?, 'VINYL_DAMAGE', ?, 'RESOLVED', now())",
				UUID.randomUUID(), independentCar, independent.managerId(), "A " + DRIVER_NAME + " viu o vinil levantado.");
		return new Finished(campaign, fleetCar, independentCar, noShow);
	}

	private ResultActions report(UUID campaign, String token) throws Exception {
		return mvc.perform(get("/api/v1/campaigns/{id}/report", campaign).header(HttpHeaders.AUTHORIZATION, token));
	}

	private void municipality(UUID campaignVehicle, String municipality, String km) {
		jdbc.update("INSERT INTO campaign_vehicle_km_municipality (id, campaign_vehicle_id, municipality, km) VALUES (?, ?, ?, CAST(? AS numeric))",
				UUID.randomUUID(), campaignVehicle, municipality, km);
	}

	private UUID campaign(Agency agency, String status, int vehicles) {
		UUID id = CampaignTestData.campaign(jdbc, agency.organizationId(), status, LocalDate.now().plusDays(20));
		jdbc.update("UPDATE campaign SET vehicles_required = ?, advertiser_org_id = ?, plan_name = 'Profissional', plan_fee_per_vehicle = 5 WHERE id = ?",
				vehicles, agency.advertiserId(), id);
		return id;
	}

	private UUID vehicle(UUID campaign, Participant participant, String status) {
		UUID participation = CampaignTestData.participation(jdbc, campaign, participant.organizationId(), participant.driverId(), status);
		jdbc.update("UPDATE campaign_zone SET excluded_municipalities = '{}' WHERE campaign_id = ?", campaign);
		return participation;
	}

	private String plate(UUID campaignVehicle) {
		return jdbc.queryForObject("SELECT plate FROM campaign_vehicle WHERE id = ?", String.class, campaignVehicle);
	}

	private UUID photo(UUID campaignVehicle, String kind, UUID takenBy) {
		UUID device = UUID.randomUUID();
		jdbc.update("INSERT INTO capture_device (id, user_id, platform, public_key_jwk, key_thumbprint) VALUES (?, ?, 'ANDROID', '{}'::jsonb, ?)", device,
				takenBy, device.toString().replace("-", ""));
		UUID file = CampaignTestData.storedFile(jdbc, takenBy);
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO photo (id, campaign_vehicle_id, kind, angle, file_id, file_url, sha256, nonce, captured_at, latitude, longitude, signature, "
						+ "device_id, taken_by) VALUES (?, ?, ?, 'FRONT', ?, ?, ?, ?, now(), 38.7, -9.1, 'assinatura', ?, ?)",
				id, campaignVehicle, kind, file, "https://ficheiros.test/" + file + ".jpg", "c".repeat(64), id.toString(), device, takenBy);
		return id;
	}

	private UUID installer() {
		return transactions.execute(status -> {
			Organization company = organizations.saveAndFlush(Organization.register(OrganizationType.INSTALLER_COMPANY, "Instaladora " + suffix(),
					TaxNumber.of(validTaxNumber("5")), EmailAddress.of("instaladora." + suffix() + "@exemplo.pt")));
			return users.saveAndFlush(new User(company.getId(), "Rui Instalador", EmailAddress.of("rui." + suffix() + "@exemplo.pt"),
					Set.of(UserRole.INSTALLER))).getId();
		});
	}

	private Participant participant() {
		return participant(OrganizationType.INDEPENDENT);
	}

	private Participant participant(OrganizationType type) {
		String name = FLEET_NAME + " " + suffix();
		Set<UserRole> roles = Set.of(UserRole.FLEET_MANAGER);
		if (type == OrganizationType.INDEPENDENT) {
			roles = Set.of(UserRole.INDEPENDENT_DRIVER);
			name = DRIVER_NAME;
		}
		String organizationName = name;
		Set<UserRole> managerRoles = roles;
		return transactions.execute(status -> {
			Organization organization = organizations.saveAndFlush(Organization.register(type, organizationName, TaxNumber.of(validTaxNumber("2")),
					EmailAddress.of("conta." + suffix() + "@exemplo.pt")));
			User manager = users.saveAndFlush(new User(organization.getId(), DRIVER_NAME, EmailAddress.of(suffix() + "." + DRIVER_EMAIL), managerRoles));
			return new Participant(organization.getId(), organizationName, manager.getId(), manager.getId());
		});
	}

	private Agency agency(UUID planId) {
		String subject = UUID.randomUUID().toString();
		String brandSubject = UUID.randomUUID().toString();
		return transactions.execute(status -> {
			Organization agency = organizations.saveAndFlush(Organization.register(OrganizationType.AGENCY, "Agência " + suffix(),
					TaxNumber.of(validTaxNumber("5")), EmailAddress.of("agencia." + suffix() + "@exemplo.pt")));
			User user = new User(agency.getId(), "Gestora da agência", EmailAddress.of(subject + "@exemplo.pt"), Set.of(UserRole.AGENCY_USER));
			user.linkIdentity(subject);
			users.saveAndFlush(user);
			agency.subscribe(planId, ServicePackage.WITH_PAYMENTS, false);
			organizations.saveAndFlush(agency);
			Organization advertiser = organizations.saveAndFlush(Organization.registerAdvertiser(agency.getId(), "Marca Cliente",
					TaxNumber.of(validTaxNumber("5")), EmailAddress.of("marca." + suffix() + "@exemplo.pt")));
			User brandUser = new User(advertiser.getId(), "Gestora da marca", EmailAddress.of(brandSubject + "@exemplo.pt"), Set.of(UserRole.ADVERTISER_USER));
			brandUser.linkIdentity(brandSubject);
			users.saveAndFlush(brandUser);
			return new Agency(agency.getId(), advertiser.getId(), subject, brandSubject);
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

	private record Agency(UUID organizationId, UUID advertiserId, String subject, String brandSubject) {
	}

	private record Finished(UUID campaign, UUID fleetCar, UUID independentCar, UUID noShow) {
	}

	private record Participant(UUID organizationId, String name, UUID managerId, UUID driverId) {
	}

}

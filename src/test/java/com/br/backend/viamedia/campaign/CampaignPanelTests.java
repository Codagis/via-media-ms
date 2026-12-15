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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CampaignPanelTests extends SecurityTestSupport {

	private static final UUID BASIC_PLAN = UUID.fromString("01930000-0000-7000-8000-000000000101");

	private static final UUID PROFESSIONAL_PLAN = UUID.fromString("01930000-0000-7000-8000-000000000102");

	private static final String DRIVER_NAME = "Joana Condutora";

	private static final String DRIVER_EMAIL = "joana.condutora@exemplo.pt";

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
	void dashboardShowsSlotsFunnelKmDamagesIncidentsAndReceiptsWithoutDriverData() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN);
		UUID campaign = campaign(agency, "ACTIVE", 3);
		Participant installed = participant();
		Participant waiting = participant();
		Participant gone = participant();
		UUID active = vehicle(campaign, installed, "ACTIVE");
		UUID awaiting = vehicle(campaign, waiting, "AWAITING_CONFIRMATION");
		vehicle(campaign, gone, "RELEASED");
		jdbc.update("UPDATE campaign_vehicle SET installed_at = now() - interval '5 days', km_total = 120.5 WHERE id = ?", active);
		jdbc.update("UPDATE campaign_vehicle SET confirmation_requested_at = now() WHERE id = ?", awaiting);
		jdbc.update("UPDATE offer SET status = 'VEHICLES_ASSIGNED', accepted_at = now(), accepted_by = ?, accepted_sha256 = ?, "
				+ "accepted_contract_id = ? WHERE organization_id = ?", installed.managerId(), "b".repeat(64), contract(campaign), installed.organizationId());
		km(active, LocalDate.now().minusDays(2), "70.25");
		km(active, LocalDate.now().minusDays(1), "50.25");
		UUID installer = installer();
		UUID photo = photo(active, "POST_INSTALL", installer);
		photo(active, "PRE_INSTALL", installer);
		jdbc.update("INSERT INTO damage_record (id, campaign_vehicle_id, note, photo_id, recorded_by) VALUES (?, ?, 'Risco na porta', ?, ?)",
				UUID.randomUUID(), active, photo, installer);
		jdbc.update("INSERT INTO incident (id, campaign_vehicle_id, reporter_id, type, description, status) VALUES (?, ?, ?, 'VINYL_DAMAGE', ?, 'OPEN')",
				UUID.randomUUID(), active, installed.managerId(), "A " + DRIVER_NAME + " viu o vinil levantado.");
		receipt(campaign, installed.organizationId(), installed.managerId());

		MvcResult result = mvc.perform(get("/api/v1/campaigns/{id}/dashboard", campaign).header(HttpHeaders.AUTHORIZATION, bearer(agency.subject())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.campaign.id").value(campaign.toString()))
				.andExpect(jsonPath("$.campaign.status").value("ACTIVE"))
				.andExpect(jsonPath("$.kmTracking").value(true))
				.andExpect(jsonPath("$.kmTrackingNotice").value(nullValue()))
				.andExpect(jsonPath("$.slots.contracted").value(3))
				.andExpect(jsonPath("$.slots.reserved").value(2))
				.andExpect(jsonPath("$.slots.confirmed").value(1))
				.andExpect(jsonPath("$.slots.installed").value(1))
				.andExpect(jsonPath("$.slots.active").value(1))
				.andExpect(jsonPath("$.slots.pending").value(1))
				.andExpect(jsonPath("$.slots.released").value(1))
				.andExpect(jsonPath("$.zones", hasSize(1)))
				.andExpect(jsonPath("$.zones[0].label").value("Nacional"))
				.andExpect(jsonPath("$.zones[0].reserved").value(2))
				.andExpect(jsonPath("$.participation.notified").value(nullValue()))
				.andExpect(jsonPath("$.participation.offered").value(3))
				.andExpect(jsonPath("$.participation.accepted").value(1))
				.andExpect(jsonPath("$.participation.assigned").value(3))
				.andExpect(jsonPath("$.confirmation.unconfirmed", contains(plate(awaiting))))
				.andExpect(jsonPath("$.confirmation.openSlots").value(1))
				.andExpect(jsonPath("$.kmTotal").value(120.5))
				.andExpect(jsonPath("$.kmByDay", hasSize(2)))
				.andExpect(jsonPath("$.kmByDay[0].date").value(LocalDate.now().minusDays(2).toString()))
				.andExpect(jsonPath("$.kmByDay[0].km").value(70.25))
				.andExpect(jsonPath("$.kmByPlate[0].plate").value(plate(active)))
				.andExpect(jsonPath("$.kmByPlate[0].km").value(120.5))
				.andExpect(jsonPath("$.kmByPlate[0].photos").value(2))
				.andExpect(jsonPath("$.damages[0].plate").value(plate(active)))
				.andExpect(jsonPath("$.damages[0].note").value("Risco na porta"))
				.andExpect(jsonPath("$.damages[0].photoUrl").value("https://r2.test/ficheiro-assinado"))
				.andExpect(jsonPath("$.damages[0].recordedBy").value("Rui Instalador"))
				.andExpect(jsonPath("$.incidents[0].plate").value(plate(active)))
				.andExpect(jsonPath("$.incidents[0].type").value("VINYL_DAMAGE"))
				.andExpect(jsonPath("$.incidents[0].status").value("OPEN"))
				.andExpect(jsonPath("$.receipts[0].beneficiaryName").value("Motorista independente"))
				.andExpect(jsonPath("$.receipts[0].fileName").value(matchesPattern("recibo-1-[0-9a-f]{8}\\.pdf")))
				.andExpect(jsonPath("$.receipts[0].status").value("INVOICE_UPLOADED"))
				.andExpect(jsonPath("$.receipts[0].fileId").doesNotExist())
				.andReturn();
		String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
		assertThat(body).doesNotContain(DRIVER_NAME).doesNotContain(DRIVER_EMAIL).doesNotContain("driverId").doesNotContain("driverName");
	}

	@Test
	void withoutTheKmFeatureTheKilometersAndTheMapAreHidden() throws Exception {
		Agency agency = agency(BASIC_PLAN);
		UUID campaign = campaign(agency, "ACTIVE", 1);
		Participant participant = participant();
		UUID active = vehicle(campaign, participant, "ACTIVE");
		jdbc.update("UPDATE campaign_vehicle SET installed_at = now(), km_total = 300 WHERE id = ?", active);
		km(active, LocalDate.now().minusDays(1), "300");
		String token = bearer(agency.subject());

		mvc.perform(get("/api/v1/campaigns/{id}/dashboard", campaign).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.kmTracking").value(false))
				.andExpect(jsonPath("$.kmTrackingNotice").value(
						"Os quilómetros e o mapa não estão incluídos no seu plano: mude para um plano com a função Quilómetros."))
				.andExpect(jsonPath("$.kmTotal").value(0))
				.andExpect(jsonPath("$.kmByDay", hasSize(0)))
				.andExpect(jsonPath("$.kmByPlate[0].km").value(0));
		mvc.perform(get("/api/v1/campaigns/{id}/vehicles", campaign).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$[0].kmTotal").value(0));
		mvc.perform(get("/api/v1/campaigns/{id}/positions", campaign).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.detail").value(
						"Os quilómetros e o mapa não estão incluídos no seu plano: mude para um plano com a função Quilómetros."));
	}

	@Test
	void mapShowsTheLastPositionWithOneHourDelayAndNoDriver() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN);
		UUID campaign = campaign(agency, "ACTIVE", 2);
		Participant participant = participant();
		UUID active = vehicle(campaign, participant, "ACTIVE");
		UUID reserved = vehicle(campaign, participant(), "RESERVED");
		gps(active, participant.managerId(), Instant.now().minus(3, ChronoUnit.HOURS), 38.70);
		gps(active, participant.managerId(), Instant.now().minus(90, ChronoUnit.MINUTES), 38.72);
		gps(active, participant.managerId(), Instant.now().minus(10, ChronoUnit.MINUTES), 38.75);
		gps(reserved, participant.managerId(), Instant.now().minus(2, ChronoUnit.HOURS), 41.15);

		mvc.perform(get("/api/v1/campaigns/{id}/positions", campaign).header(HttpHeaders.AUTHORIZATION, bearer(agency.subject())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].campaignVehicleId").value(active.toString()))
				.andExpect(jsonPath("$[0].plate").value(plate(active)))
				.andExpect(jsonPath("$[0].category").value("STANDARD"))
				.andExpect(jsonPath("$[0].lat").value(38.72))
				.andExpect(jsonPath("$[0].userId").doesNotExist());
	}

	@Test
	void vehiclesAndPhotosByPlateNeverIdentifyTheDriver() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN);
		UUID campaign = campaign(agency, "INSTALLING", 2);
		Participant participant = participant();
		UUID installed = vehicle(campaign, participant, "INSTALLED");
		UUID confirmed = vehicle(campaign, participant(), "CONFIRMED");
		UUID installer = installer();
		photo(installed, "POST_INSTALL", installer);
		photo(installed, "DAMAGE", installer);
		String token = bearer(agency.subject());

		MvcResult result = mvc.perform(get("/api/v1/campaigns/{id}/vehicles", campaign).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[*].plate", containsInAnyOrder(plate(installed), plate(confirmed))))
				.andExpect(jsonPath("$[0].zone").value("Nacional"))
				.andExpect(jsonPath("$[0].category").value("STANDARD"))
				.andExpect(jsonPath("$[0].vehicleLabel").value("Toyota Corolla"))
				.andReturn();
		assertThat(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).doesNotContain(DRIVER_NAME).doesNotContain("driver");
		mvc.perform(get("/api/v1/campaigns/{id}/vehicles", campaign).param("status", "CONFIRMED").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$[*].id", contains(confirmed.toString())));
		mvc.perform(get("/api/v1/campaigns/{id}/vehicles", campaign).param("plate", plate(installed).toLowerCase()).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$[*].id", contains(installed.toString())));

		mvc.perform(get("/api/v1/campaigns/{id}/photos", campaign).param("plate", plate(installed)).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].kind").value("POST_INSTALL"))
				.andExpect(jsonPath("$[0].url").value("https://r2.test/ficheiro-assinado"))
				.andExpect(jsonPath("$[0].latitude").doesNotExist())
				.andExpect(jsonPath("$[0].takenBy").doesNotExist());
		mvc.perform(get("/api/v1/campaigns/{id}/photos", campaign).param("plate", "ZZ-99-ZZ").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/v1/campaigns/{id}/photos", campaign).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isBadRequest());
	}

	@Test
	void cancellingReleasesEveryReservationSoTheCarsAreFreeAndWarnsTheParticipants() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN);
		UUID campaign = campaign(agency, "INSTALLING", 2);
		Participant first = participant(OrganizationType.FLEET);
		Participant second = participant();
		UUID reserved = vehicle(campaign, first, "RESERVED");
		UUID finalConfirmed = vehicle(campaign, second, "FINAL_CONFIRMED");

		mvc.perform(post("/api/v1/campaigns/{id}/cancel", campaign).header(HttpHeaders.AUTHORIZATION, bearer(agency.subject()))
						.contentType(MediaType.APPLICATION_JSON).content("{\"reason\": \"  A marca desistiu da ação.  \"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"))
				.andExpect(jsonPath("$.enrollmentClosed").value(true));

		assertThat(jdbc.queryForObject("SELECT cancel_reason FROM campaign WHERE id = ?", String.class, campaign)).isEqualTo("A marca desistiu da ação.");
		assertThat(jdbc.queryForObject("SELECT cancelled_at IS NOT NULL FROM campaign WHERE id = ?", Boolean.class, campaign)).isTrue();
		assertThat(jdbc.queryForList("SELECT status FROM campaign_vehicle WHERE id IN (?, ?)", String.class, reserved, finalConfirmed))
				.containsOnly("RELEASED");
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE user_id IN (?, ?) AND title = 'Campanha cancelada'", Integer.class,
				first.managerId(), second.managerId())).isEqualTo(2);
		assertThat(jdbc.queryForObject("SELECT link FROM notification WHERE user_id = ?", String.class, first.managerId()))
				.isEqualTo("/fleet/campaigns/" + campaign);
		assertThat(jdbc.queryForObject("SELECT link FROM notification WHERE user_id = ?", String.class, second.managerId()))
				.isEqualTo("/driver/campaigns/" + campaign);
		assertThat(jdbc.queryForObject("SELECT message FROM domain_event WHERE campaign_id = ? AND type = 'CAMPAIGN_CANCELLED'", String.class, campaign))
				.isEqualTo("Campanha cancelada: A marca desistiu da ação.");

		UUID other = campaign(agency(PROFESSIONAL_PLAN), "OPEN", 1);
		UUID vehicleId = jdbc.queryForObject("SELECT vehicle_id FROM campaign_vehicle WHERE id = ?", UUID.class, reserved);
		jdbc.update("INSERT INTO offer (id, campaign_id, organization_id, vehicles_offered) VALUES (?, ?, ?, 1)", UUID.randomUUID(), other,
				first.organizationId());
		jdbc.update("INSERT INTO campaign_zone (id, campaign_id, scope, vehicles) VALUES (?, ?, 'NATIONAL', 1)", UUID.randomUUID(), other);
		jdbc.update("INSERT INTO campaign_vehicle (id, campaign_id, offer_id, organization_id, vehicle_id, plate, vehicle_label, category, zone_id, status, "
						+ "status_changed_at, damage_policy, slot_date, slot_time, slot_location, booked_from, booked_to) "
						+ "SELECT ?, cmp.id, ofr.id, ofr.organization_id, ?, 'AA-00-AA', 'Toyota Corolla', 'STANDARD', czn.id, 'RESERVED', now(), 'DO_NOT_APPLY', "
						+ "cmp.installation_date, '10:00', 'Lisboa', cmp.starts_on, cmp.ends_on FROM campaign cmp "
						+ "JOIN offer ofr ON ofr.campaign_id = cmp.id JOIN campaign_zone czn ON czn.campaign_id = cmp.id WHERE cmp.id = ?",
				UUID.randomUUID(), vehicleId, other);
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM campaign_vehicle WHERE vehicle_id = ? AND status = 'RESERVED'", Integer.class, vehicleId))
				.isEqualTo(1);
	}

	@Test
	void cancellingIsRefusedOnceTheCampaignIsOnTheRoad() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN);
		String token = bearer(agency.subject());
		UUID active = campaign(agency, "ACTIVE", 1);
		UUID installing = campaign(agency, "INSTALLING", 2);
		vehicle(installing, participant(), "INSTALLED");
		UUID cancelled = campaign(agency, "CANCELLED", 1);
		UUID draft = campaign(agency, "DRAFT", 1);

		cancel(active, token, "Mudança de planos.")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.detail").value("Só é possível cancelar a campanha antes de ficar ativa."));
		cancel(installing, token, "Mudança de planos.")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Já há carros com o vinil aplicado: fale com a Via Media para cancelar esta campanha."));
		cancel(cancelled, token, "Mudança de planos.")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("A campanha já está cancelada."));
		mvc.perform(post("/api/v1/campaigns/{id}/cancel", draft).header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content("{\"reason\": \"   \"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.reason").value("Indique o motivo do cancelamento."));
		assertThat(jdbc.queryForList("SELECT status FROM campaign WHERE id IN (?, ?, ?)", String.class, active, installing, draft))
				.containsExactlyInAnyOrder("ACTIVE", "INSTALLING", "DRAFT");
		cancel(draft, token, "Rascunho que já não serve.").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
	}

	@Test
	void releasingACarWithoutAnswerReopensTheSlotAndWarnsTheParticipant() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN);
		UUID campaign = campaign(agency, "FILLED", 1);
		jdbc.update("UPDATE campaign SET vehicles_confirmed = 1 WHERE id = ?", campaign);
		Participant participant = participant();
		UUID awaiting = vehicle(campaign, participant, "AWAITING_CONFIRMATION");
		jdbc.update("UPDATE campaign_vehicle SET confirmation_requested_at = now() - interval '2 days' WHERE id = ?", awaiting);
		String token = bearer(agency.subject());

		mvc.perform(post("/api/v1/campaigns/{id}/vehicles/{vehicle}/release", campaign, awaiting).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(awaiting.toString()))
				.andExpect(jsonPath("$.status").value("RELEASED"))
				.andExpect(jsonPath("$.confirmationAnswer").value("NO_RESPONSE"));

		assertThat(jdbc.queryForMap("SELECT status, vehicles_confirmed FROM campaign WHERE id = ?", campaign))
				.containsEntry("status", "OPEN").containsEntry("vehicles_confirmed", 0);
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE user_id = ? AND title = 'Carro retirado da campanha'", Integer.class,
				participant.managerId())).isEqualTo(1);
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM domain_event WHERE campaign_id = ? AND type = 'VEHICLE_RELEASED'", Integer.class, campaign))
				.isEqualTo(1);
		mvc.perform(get("/api/v1/campaigns/{id}/dashboard", campaign).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.events[0].type").value("VEHICLE_RELEASED"))
				.andExpect(jsonPath("$.confirmation.openSlots").value(1));

		mvc.perform(post("/api/v1/campaigns/{id}/vehicles/{vehicle}/release", campaign, awaiting).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Só é possível retirar carros que estão à espera de confirmação."));
		UUID elsewhere = vehicle(campaign(agency, "OPEN", 1), participant(), "AWAITING_CONFIRMATION");
		mvc.perform(post("/api/v1/campaigns/{id}/vehicles/{vehicle}/release", campaign, elsewhere).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNotFound());
	}

	@Test
	void receiptsComeInOneZipWithNeutralNames() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN);
		UUID campaign = campaign(agency, "ACTIVE", 2);
		Participant fleet = participant(OrganizationType.FLEET);
		Participant independent = participant();
		receipt(campaign, fleet.organizationId(), fleet.managerId());
		receipt(campaign, independent.organizationId(), independent.managerId());
		when(storage.open(anyString(), anyString())).thenAnswer(invocation -> new ByteArrayInputStream("PDF".getBytes(StandardCharsets.UTF_8)));
		String token = bearer(agency.subject());

		mvc.perform(get("/api/v1/campaigns/{id}/dashboard", campaign).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.receipts[*].beneficiaryName", containsInAnyOrder(fleet.name(), "Motorista independente")));
		MvcResult started = mvc.perform(get("/api/v1/campaigns/{id}/receipts/archive", campaign).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andReturn();
		MvcResult result = mvc.perform(asyncDispatch(started))
				.andExpect(status().isOk())
				.andExpect(content().contentType("application/zip"))
				.andReturn();
		List<String> names = new ArrayList<>();
		try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(result.getResponse().getContentAsByteArray()))) {
			for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
				names.add(entry.getName());
			}
		}
		assertThat(names).hasSize(2).allMatch(name -> name.matches("recibo-1-[0-9a-f]{8}\\.pdf"));

		UUID empty = campaign(agency, "OPEN", 1);
		mvc.perform(get("/api/v1/campaigns/{id}/receipts/archive", empty).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Ainda não há recibos nesta campanha."));
	}

	@Test
	void onlyTheOwningAgencyUsesThePanel() throws Exception {
		Agency owner = agency(PROFESSIONAL_PLAN);
		Agency stranger = agency(PROFESSIONAL_PLAN);
		UUID campaign = campaign(owner, "OPEN", 1);
		UUID awaiting = vehicle(campaign, participant(), "AWAITING_CONFIRMATION");
		String strangerToken = bearer(stranger.subject());
		String fleet = bearer(person(Set.of(UserRole.FLEET_MANAGER), user -> {
		}));
		String brand = bearer(person(Set.of(UserRole.ADVERTISER_USER), user -> {
		}));

		for (String path : List.of("/dashboard", "/vehicles", "/positions", "/receipts/archive")) {
			mvc.perform(get("/api/v1/campaigns/{id}" + path, campaign).header(HttpHeaders.AUTHORIZATION, strangerToken)).andExpect(status().isNotFound());
			mvc.perform(get("/api/v1/campaigns/{id}" + path, campaign).header(HttpHeaders.AUTHORIZATION, fleet)).andExpect(status().isForbidden());
			mvc.perform(get("/api/v1/campaigns/{id}" + path, campaign).header(HttpHeaders.AUTHORIZATION, brand)).andExpect(status().isForbidden());
			mvc.perform(get("/api/v1/campaigns/{id}" + path, campaign)).andExpect(status().isUnauthorized());
		}
		mvc.perform(get("/api/v1/campaigns/{id}/photos", campaign).param("plate", plate(awaiting)).header(HttpHeaders.AUTHORIZATION, strangerToken))
				.andExpect(status().isNotFound());
		cancel(campaign, strangerToken, "Não é minha.").andExpect(status().isNotFound());
		cancel(campaign, fleet, "Não é minha.").andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/campaigns/{id}/vehicles/{vehicle}/release", campaign, awaiting).header(HttpHeaders.AUTHORIZATION, strangerToken))
				.andExpect(status().isNotFound());
		assertThat(jdbc.queryForObject("SELECT status FROM campaign WHERE id = ?", String.class, campaign)).isEqualTo("OPEN");
		assertThat(jdbc.queryForObject("SELECT status FROM campaign_vehicle WHERE id = ?", String.class, awaiting)).isEqualTo("AWAITING_CONFIRMATION");
	}

	private ResultActions cancel(UUID campaign, String token, String reason) throws Exception {
		return mvc.perform(post("/api/v1/campaigns/{id}/cancel", campaign).header(HttpHeaders.AUTHORIZATION, token)
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\": \"" + reason + "\"}"));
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

	private UUID contract(UUID campaign) {
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO campaign_contract (id, campaign_id, contract_version, terms, sha256) VALUES (?, ?, 1, '{}'::jsonb, ?)", id, campaign,
				"b".repeat(64));
		return id;
	}

	private String plate(UUID campaignVehicle) {
		return jdbc.queryForObject("SELECT plate FROM campaign_vehicle WHERE id = ?", String.class, campaignVehicle);
	}

	private void km(UUID campaignVehicle, LocalDate day, String km) {
		jdbc.update("INSERT INTO campaign_vehicle_km_daily (id, campaign_vehicle_id, day, km) VALUES (?, ?, ?, CAST(? AS numeric))", UUID.randomUUID(),
				campaignVehicle, java.sql.Date.valueOf(day), km);
	}

	private void gps(UUID campaignVehicle, UUID userId, Instant at, double latitude) {
		jdbc.update("INSERT INTO gps_point (campaign_vehicle_id, user_id, recorded_at, latitude, longitude, accuracy_m, accepted) VALUES (?, ?, ?, ?, -9.14, 5, true)",
				campaignVehicle, userId, Timestamp.from(at), latitude);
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

	private void receipt(UUID campaign, UUID beneficiary, UUID uploadedBy) {
		UUID file = CampaignTestData.storedFile(jdbc, uploadedBy);
		jdbc.update("INSERT INTO payout_request (id, beneficiary_org_id, campaign_id, installment, period_from, period_to, due_on, amount, status, paid_by, "
						+ "invoice_type, invoice_file_id, invoice_url, invoice_amount, invoice_uploaded_at) "
						+ "VALUES (?, ?, ?, 1, current_date, current_date, current_date, 100, 'INVOICE_UPLOADED', 'AGENCY', 'FREELANCE_RECEIPT', ?, ?, 100, now())",
				UUID.randomUUID(), beneficiary, campaign, file, "https://ficheiros.test/" + file + ".pdf");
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
		String name = "Conta " + suffix();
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
			return new Agency(agency.getId(), advertiser.getId(), subject);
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

	private record Agency(UUID organizationId, UUID advertiserId, String subject) {
	}

	private record Participant(UUID organizationId, String name, UUID managerId, UUID driverId) {
	}

}

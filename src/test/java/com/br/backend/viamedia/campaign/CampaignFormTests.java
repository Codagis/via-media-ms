package com.br.backend.viamedia.campaign;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.ServicePackage;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Formulário da campanha (T-02.02): rascunho com a sugestão de preço, edição com versão, publicação com o snapshot
 * congelado e o plano fixo, e o acesso só da empresa de publicidade dona da campanha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class CampaignFormTests extends SecurityTestSupport {

	private static final UUID BASIC_PLAN = UUID.fromString("01930000-0000-7000-8000-000000000101");

	private static final UUID PROFESSIONAL_PLAN = UUID.fromString("01930000-0000-7000-8000-000000000102");

	private static final UUID COMPLETE_PLAN = UUID.fromString("01930000-0000-7000-8000-000000000103");

	private static final LocalDate STARTS_ON = LocalDate.now(ZoneId.of("Europe/Lisbon")).plusDays(10);

	@Autowired
	MockMvc mvc;

	@Autowired
	JsonMapper json;

	@Autowired
	JdbcTemplate jdbc;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void quoteFollowsTheFormulaAndShowsTheDetail() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN, true);
		Map<String, Object> body = new HashMap<>();
		body.put("categories", List.of("STANDARD"));
		body.put("districts", List.of("Lisboa"));
		body.put("startsOn", STARTS_ON.toString());
		body.put("endsOn", STARTS_ON.plusDays(89).toString());
		body.put("applicationTypes", List.of("FRONT_DOORS", "REAR_DOORS"));
		body.put("vinylSize", "MEDIUM");
		body.put("vehiclesRequired", 30);

		mvc.perform(post("/api/v1/pricing/quote").header(HttpHeaders.AUTHORIZATION, bearer(agency.subject())).contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(body)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.months").value(3))
				.andExpect(jsonPath("$.breakdown[0].category").value("STANDARD"))
				.andExpect(jsonPath("$.breakdown[0].perVehicle").value(360.00))
				.andExpect(jsonPath("$.suggestedMonthly").value(120.00))
				.andExpect(jsonPath("$.monthlyAmount").value(120.00))
				.andExpect(jsonPath("$.amountPerVehicle").value(360.00))
				.andExpect(jsonPath("$.participantsTotal").value(10800.00))
				.andExpect(jsonPath("$.platformFee").value(450.00))
				.andExpect(jsonPath("$.agencyTotal").value(11250.00))
				.andExpect(jsonPath("$.factors[0].value").value("90 dias (3 meses)"))
				.andExpect(jsonPath("$.factors[1].value").value("×1.15"))
				.andExpect(jsonPath("$.factors[2].label").value("Locais da aplicação (2)"))
				.andExpect(jsonPath("$.factors[2].value").value("×1.00"))
				.andExpect(jsonPath("$.factors[4].value").value("−5%"));

		body.put("endsOn", STARTS_ON.minusDays(1).toString());
		mvc.perform(post("/api/v1/pricing/quote").header(HttpHeaders.AUTHORIZATION, bearer(agency.subject())).contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(body)))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.endsOn").value("O fim tem de ser depois do início."));
	}

	@Test
	void draftTakesItsVacanciesFromTheZonesAndKeepsTheQuote() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN, true);
		String token = bearer(agency.subject());

		create(campaignBody(agency.advertiserId()), token)
				.andExpect(status().isCreated())
				.andExpect(header().string(HttpHeaders.LOCATION, matchesPattern("/api/v1/campaigns/[0-9a-f-]{36}")))
				.andExpect(jsonPath("$.status").value("DRAFT"))
				.andExpect(jsonPath("$.vehiclesRequired").value(30))
				.andExpect(jsonPath("$.zones", hasSize(3)))
				.andExpect(jsonPath("$.advertiserOrgId").value(agency.advertiserId().toString()))
				.andExpect(jsonPath("$.advertiserName").value("Marca Cliente"))
				.andExpect(jsonPath("$.monthlyAmount").value(100.00))
				.andExpect(jsonPath("$.amountPerVehicle").value(300.00))
				.andExpect(jsonPath("$.paymentBy").value("VIA_MEDIA"))
				.andExpect(jsonPath("$.quote.breakdown[0].perVehicle").value(360.00))
				.andExpect(jsonPath("$.quote.participantsTotal").value(9000.00))
				.andExpect(jsonPath("$.quote.platformFee").value(450.00))
				.andExpect(jsonPath("$.snapshot").doesNotExist())
				.andExpect(jsonPath("$.planName").doesNotExist());
	}

	@Test
	void invalidFormIsRefusedWithEveryProblemAtOnce() throws Exception {
		Agency agency = agency(BASIC_PLAN, true);
		Agency other = agency(PROFESSIONAL_PLAN, true);
		String token = bearer(agency.subject());

		Map<String, Object> body = campaignBody(other.advertiserId());
		body.put("endsOn", STARTS_ON.minusDays(1).toString());
		body.put("installation", Map.of("date", STARTS_ON.plusDays(1).toString(), "time", "10:00", "location", "Oficina"));
		body.put("categories", List.of("STANDARD", "PREMIUM"));
		body.put("applicationTypes", List.of("INTERIOR"));
		body.put("zones", List.of(Map.of("scope", "MUNICIPALITY", "district", "Lisboa", "municipality", "Porto", "vehicles", 3)));
		create(body, token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.fields.advertiserOrgId").value("Escolha a marca entre os seus clientes."))
				.andExpect(jsonPath("$.fields.endsOn").value("O fim tem de ser depois do início."))
				.andExpect(jsonPath("$.fields.installation").value("A instalação tem de ser até ao início da campanha."))
				.andExpect(jsonPath("$.fields.categories").value("O seu plano só inclui a categoria Standard. Mude de plano para escolher outras."))
				.andExpect(jsonPath("$.fields.interiorItems").value("Indique o que vai no interior do veículo."))
				.andExpect(jsonPath("$.fields.zones").value("Escolha o distrito e o concelho da lista."));

		Map<String, Object> incomplete = campaignBody(agency.advertiserId());
		incomplete.remove("title");
		incomplete.put("zones", List.of());
		create(incomplete, token)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.title").value("Indique o título da campanha."))
				.andExpect(jsonPath("$.fields.zones").value("Indique pelo menos uma zona."));
	}

	@Test
	void publishingFreezesTheTermsAndThePlanPrice() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN, true);
		String token = bearer(agency.subject());
		JsonNode draft = json.readTree(create(campaignBody(agency.advertiserId()), token).andReturn().getResponse().getContentAsString());
		String id = draft.get("id").asString();
		long version = draft.get("version").asLong();

		Map<String, Object> edited = campaignBody(agency.advertiserId());
		edited.put("title", "Campanha de verão");
		edited.put("zones", List.of(Map.of("scope", "DISTRICT", "district", "Lisboa", "vehicles", 12, "excluded", List.of("Sintra"))));
		edited.put("version", version);
		update(id, edited, token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Campanha de verão"))
				.andExpect(jsonPath("$.vehiclesRequired").value(12))
				.andExpect(jsonPath("$.zones", hasSize(1)))
				.andExpect(jsonPath("$.zones[0].excluded[0]").value("Sintra"));
		update(id, edited, token)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("conflict"));

		mvc.perform(post("/api/v1/campaigns/" + id + "/publish").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("OPEN"))
				.andExpect(jsonPath("$.publishedAt").exists())
				.andExpect(jsonPath("$.planName").value("Profissional"))
				.andExpect(jsonPath("$.planFeePerVehicle").value(5.00))
				.andExpect(jsonPath("$.noShowChecks").value(true))
				.andExpect(jsonPath("$.snapshot.version").value(1))
				.andExpect(jsonPath("$.snapshot.sha256").value(matchesPattern("[0-9a-f]{64}")))
				.andExpect(jsonPath("$.snapshot.terms.title").value("Campanha de verão"))
				.andExpect(jsonPath("$.snapshot.terms.vehiclesRequired").value(12));

		UUID campaignId = UUID.fromString(id);
		assertThatThrownBy(() -> jdbc.update("UPDATE campaign_contract SET terms = '{}'::jsonb WHERE campaign_id = ?", campaignId))
				.isInstanceOf(DataAccessException.class);
		jdbc.update("UPDATE organization SET plan_id = ? WHERE id = ?", COMPLETE_PLAN, agency.organizationId());
		mvc.perform(get("/api/v1/campaigns/" + id).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.planName").value("Profissional"))
				.andExpect(jsonPath("$.planFeePerVehicle").value(5.00));

		edited.put("version", json.readTree(mvc.perform(get("/api/v1/campaigns/" + id).header(HttpHeaders.AUTHORIZATION, token)).andReturn()
				.getResponse().getContentAsString()).get("version").asLong());
		update(id, edited, token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Depois de publicada, a campanha não pode ser alterada: cancele-a e crie outra."));
		mvc.perform(post("/api/v1/campaigns/" + id + "/publish").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("A campanha já foi publicada."));
		Integer contracts = jdbc.queryForObject("SELECT count(*) FROM campaign_contract WHERE campaign_id = ?", Integer.class, campaignId);
		assertThat(contracts).isEqualTo(1);
		Map<String, Object> brandPayment = jdbc.queryForMap(
				"SELECT from_org_id, to_org_id, amount, status, due_on FROM receivable WHERE campaign_id = ? AND leg = 'BRAND_TO_AGENCY'", campaignId);
		assertThat(brandPayment.get("from_org_id")).isEqualTo(agency.advertiserId());
		assertThat(brandPayment.get("to_org_id")).isEqualTo(agency.organizationId());
		assertThat(brandPayment.get("amount").toString()).isEqualTo("0.00");
		assertThat(brandPayment.get("status")).isEqualTo("PENDING");
	}

	@Test
	void onlyValidatedAgenciesPublish() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN, false);
		String token = bearer(agency.subject());
		String id = json.readTree(create(campaignBody(agency.advertiserId()), token).andReturn().getResponse().getContentAsString()).get("id").asString();

		mvc.perform(post("/api/v1/campaigns/" + id + "/publish").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Só contas validadas pela Via Media podem publicar campanhas."));
		mvc.perform(get("/api/v1/campaigns/" + id).header(HttpHeaders.AUTHORIZATION, token)).andExpect(jsonPath("$.status").value("DRAFT"));
	}

	@Test
	void onlyTheOwnerAgencySeesAndChangesTheCampaign() throws Exception {
		Agency agency = agency(PROFESSIONAL_PLAN, true);
		String id = json.readTree(create(campaignBody(agency.advertiserId()), bearer(agency.subject())).andReturn().getResponse().getContentAsString())
				.get("id").asString();
		String otherAgency = bearer(agency(PROFESSIONAL_PLAN, true).subject());
		String fleet = bearer(person(Set.of(UserRole.FLEET_MANAGER), user -> {
		}));

		mvc.perform(get("/api/v1/campaigns/" + id).header(HttpHeaders.AUTHORIZATION, otherAgency)).andExpect(status().isNotFound());
		mvc.perform(post("/api/v1/campaigns/" + id + "/publish").header(HttpHeaders.AUTHORIZATION, otherAgency)).andExpect(status().isNotFound());
		Map<String, Object> body = campaignBody(agency.advertiserId());
		body.put("version", 0);
		update(id, body, otherAgency).andExpect(status().isNotFound());
		mvc.perform(get("/api/v1/campaigns/" + id).header(HttpHeaders.AUTHORIZATION, fleet)).andExpect(status().isForbidden());
		create(body, fleet).andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/pricing/quote").header(HttpHeaders.AUTHORIZATION, fleet).contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(Map.of("categories", List.of("STANDARD"), "startsOn", STARTS_ON.toString(), "endsOn", STARTS_ON.plusDays(30).toString(),
								"applicationTypes", List.of("ROOF"), "vinylSize", "SMALL", "vehiclesRequired", 1))))
				.andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/campaigns/" + id)).andExpect(status().isUnauthorized());
	}

	private ResultActions create(Map<String, Object> body, String token) throws Exception {
		return mvc.perform(post("/api/v1/campaigns").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(body)));
	}

	private ResultActions update(String id, Map<String, Object> body, String token) throws Exception {
		return mvc.perform(put("/api/v1/campaigns/" + id).header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(body)));
	}

	private static Map<String, Object> campaignBody(UUID advertiserId) {
		Map<String, Object> body = new HashMap<>();
		body.put("advertiserOrgId", advertiserId);
		body.put("title", "Campanha de teste");
		body.put("monthlyAmount", 100);
		body.put("paymentPlan", Map.of("kind", "MONTHLY", "day", 10));
		body.put("startsOn", STARTS_ON.toString());
		body.put("endsOn", STARTS_ON.plusDays(89).toString());
		body.put("zones", List.of(
				Map.of("scope", "DISTRICT", "district", "Lisboa", "vehicles", 10, "excluded", List.of("Sintra")),
				Map.of("scope", "MUNICIPALITY", "district", "Porto", "municipality", "Porto", "vehicles", 15),
				Map.of("scope", "NATIONAL", "vehicles", 5)));
		body.put("categories", List.of("STANDARD"));
		body.put("audience", "ALL");
		body.put("applicationTypes", List.of("FRONT_DOORS", "REAR_DOORS"));
		body.put("vinylSize", "MEDIUM");
		body.put("minDailyKm", 30);
		body.put("installation", Map.of("date", STARTS_ON.minusDays(2).toString(), "time", "10:00", "location", "Oficina Central, Lisboa"));
		body.put("installRules", List.of("Carro lavado"));
		body.put("conditions", "Manter o vinil limpo.");
		return body;
	}

	private Agency agency(UUID planId, boolean approved) {
		String subject = UUID.randomUUID().toString();
		return transactions.execute(status -> {
			Organization agency = organizations.saveAndFlush(Organization.register(OrganizationType.AGENCY, "Agência " + suffix(),
					TaxNumber.of(validTaxNumber("5")), EmailAddress.of("agencia." + suffix() + "@exemplo.pt")));
			User user = new User(agency.getId(), "Gestora da agência", EmailAddress.of(subject + "@exemplo.pt"), Set.of(UserRole.AGENCY_ADMIN));
			user.linkIdentity(subject);
			users.saveAndFlush(user);
			agency.subscribe(planId, ServicePackage.WITH_PAYMENTS, false);
			if (approved) {
				agency.approve(user.getId());
			}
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

}

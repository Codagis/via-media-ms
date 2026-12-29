package com.br.backend.viamedia.payment;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.payment.service.AgencyReceivableService;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes dos pagamentos a receber da marca (T-02.09): a agência vê os pagamentos das suas campanhas, indica o valor e a
 * data (a marca é avisada), marca como recebido sem duplicar; validação e regras; passagem a em atraso no dia seguinte;
 * o que é de outra agência responde 404 e só o administrador da agência chega às rotas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class AgencyReceivableTests extends SecurityTestSupport {

	private static final String PAYMENTS = "/api/v1/agency/payments";

	private static final String RECEIVABLES = "/api/v1/agency/receivables/";

	private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	AgencyReceivableService service;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void theAgencyAgreesTheValueAndMarksItReceived() throws Exception {
		Agency agency = agency(UserRole.AGENCY_ADMIN);
		UUID campaign = campaign(agency, "OPEN", "Campanha de inverno");
		UUID receivable = receivable(campaign, agency, "0", today().plusDays(20));
		String token = bearer(agency.subject());

		mvc.perform(get(PAYMENTS).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.toReceive", hasSize(1)))
				.andExpect(jsonPath("$.toReceive[0].id").value(receivable.toString()))
				.andExpect(jsonPath("$.toReceive[0].campaignTitle").value("Campanha de inverno"))
				.andExpect(jsonPath("$.toReceive[0].leg").value("BRAND_TO_AGENCY"))
				.andExpect(jsonPath("$.toReceive[0].fromName").value(agency.brandName()))
				.andExpect(jsonPath("$.toReceive[0].toName").value(agency.name()))
				.andExpect(jsonPath("$.toReceive[0].amount").value(0))
				.andExpect(jsonPath("$.toReceive[0].status").value("PENDING"))
				.andExpect(jsonPath("$.toReceive[0].paidAt").value(nullValue()))
				.andExpect(jsonPath("$.toPlatform", hasSize(0)))
				.andExpect(jsonPath("$.direct", hasSize(0)))
				.andExpect(jsonPath("$.campaigns", hasSize(1)))
				.andExpect(jsonPath("$.campaigns[0].campaignId").value(campaign.toString()))
				.andExpect(jsonPath("$.campaigns[0].receiveDone").value(false))
				.andExpect(jsonPath("$.campaigns[0].paymentBy").value("VIA_MEDIA"))
				.andExpect(jsonPath("$.campaigns[0].payerName").value("Via Media"))
				.andExpect(jsonPath("$.campaigns[0].agencyName").value(agency.name()));

		LocalDate dueOn = today().plusDays(10);
		agree(receivable, "{\"amount\": 1500.50, \"dueOn\": \"" + dueOn + "\"}", token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.amount").value(1500.50))
				.andExpect(jsonPath("$.dueOn").value(dueOn.toString()))
				.andExpect(jsonPath("$.status").value("PENDING"));
		Integer notices = jdbc.queryForObject("SELECT count(*) FROM notification WHERE user_id = ?", Integer.class, agency.brandUserId());
		assertThat(notices).isEqualTo(1);

		agree(receivable, "{\"amount\": 1500.50, \"dueOn\": \"" + today().minusDays(1) + "\"}", token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("OVERDUE"));
		agree(receivable, "{\"amount\": 1600, \"dueOn\": \"" + dueOn + "\"}", token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.amount").value(1600))
				.andExpect(jsonPath("$.status").value("PENDING"));

		markPaid(receivable, token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PAID"))
				.andExpect(jsonPath("$.paidAt").value(notNullValue()));
		markPaid(receivable, token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PAID"));
		Integer received = jdbc.queryForObject("SELECT count(*) FROM notification WHERE user_id = ? AND title = 'Pagamento confirmado'", Integer.class,
				agency.brandUserId());
		assertThat(received).isEqualTo(1);

		mvc.perform(get(PAYMENTS).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.toReceive[0].status").value("PAID"))
				.andExpect(jsonPath("$.campaigns[0].receiveDone").value(true));
		agree(receivable, "{\"amount\": 10, \"dueOn\": \"" + dueOn + "\"}", token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.detail").value("O valor já está pago."));
	}

	@Test
	void checksTheValueAndTheDate() throws Exception {
		Agency agency = agency(UserRole.AGENCY_ADMIN);
		UUID receivable = receivable(campaign(agency, "OPEN", "Campanha"), agency, "0", today().plusDays(5));
		String token = bearer(agency.subject());

		agree(receivable, "{}", token)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.amount").value("Indique o valor."))
				.andExpect(jsonPath("$.fields.dueOn").value("Indique a data."));
		agree(receivable, "{\"amount\": 0, \"dueOn\": \"" + today() + "\"}", token)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.amount").value("Indique um valor maior que zero."));
		markPaid(receivable, token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Indique o valor e a data antes de marcar como recebido."));
	}

	@Test
	void anAgreedValueNobodyPaidBecomesOverdueTheDayAfter() {
		Agency agency = agency(UserRole.AGENCY_ADMIN);
		UUID late = receivable(campaign(agency, "ACTIVE", "Em atraso"), agency, "250.00", today().minusDays(1));
		UUID today = receivable(campaign(agency, "ACTIVE", "Vence hoje"), agency, "250.00", today());
		UUID withoutValue = receivable(campaign(agency, "ACTIVE", "Sem valor"), agency, "0", today().minusDays(3));

		service.markOverdue();

		assertThat(statusOf(late)).isEqualTo("OVERDUE");
		assertThat(statusOf(today)).isEqualTo("PENDING");
		assertThat(statusOf(withoutValue)).isEqualTo("PENDING");
	}

	@Test
	void aCancelledCampaignDropsItsUnpaidBrandPaymentButKeepsThePaidOne() throws Exception {
		Agency agency = agency(UserRole.AGENCY_ADMIN);
		UUID unpaid = receivable(campaign(agency, "CANCELLED", "Cancelada por pagar"), agency, "250.00", today().minusDays(1));
		UUID paid = receivable(campaign(agency, "CANCELLED", "Cancelada já paga"), agency, "300.00", today().minusDays(10));
		jdbc.update("UPDATE receivable SET status = 'PAID', paid_at = now() WHERE id = ?", paid);
		String token = bearer(agency.subject());

		service.markOverdue();

		assertThat(statusOf(unpaid)).isEqualTo("PENDING");
		mvc.perform(get(PAYMENTS).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.toReceive", hasSize(1)))
				.andExpect(jsonPath("$.toReceive[0].id").value(paid.toString()))
				.andExpect(jsonPath("$.campaigns", hasSize(0)));
		agree(unpaid, "{\"amount\": 100, \"dueOn\": \"" + today().plusDays(5) + "\"}", token).andExpect(status().isNotFound());
		markPaid(unpaid, token).andExpect(status().isNotFound());
		assertThat(users.hasPendingPayments(agency.organizationId())).isFalse();
		assertThat(users.hasPendingPayments(agency.brandId())).isFalse();
	}

	@Test
	void onlyTheAdminOfTheOwnerAgencyReachesThePayments() throws Exception {
		Agency owner = agency(UserRole.AGENCY_ADMIN);
		UUID receivable = receivable(campaign(owner, "OPEN", "Campanha"), owner, "0", today().plusDays(5));
		String other = bearer(agency(UserRole.AGENCY_ADMIN).subject());
		String agencyUser = bearer(agency(UserRole.AGENCY_USER).subject());
		String body = "{\"amount\": 100, \"dueOn\": \"" + today().plusDays(5) + "\"}";

		mvc.perform(get(PAYMENTS).header(HttpHeaders.AUTHORIZATION, other))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.toReceive", hasSize(0)))
				.andExpect(jsonPath("$.campaigns", hasSize(0)));
		agree(receivable, body, other)
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("not_found"));
		markPaid(receivable, other).andExpect(status().isNotFound());
		mvc.perform(get(PAYMENTS).header(HttpHeaders.AUTHORIZATION, agencyUser))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("forbidden"));
		agree(receivable, body, agencyUser).andExpect(status().isForbidden());
		mvc.perform(get(PAYMENTS)).andExpect(status().isUnauthorized());
		assertThat(statusOf(receivable)).isEqualTo("PENDING");
	}

	private ResultActions agree(UUID receivable, String body, String token) throws Exception {
		return mvc.perform(put(RECEIVABLES + receivable).header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions markPaid(UUID receivable, String token) throws Exception {
		return mvc.perform(post(RECEIVABLES + receivable + "/mark-paid").header(HttpHeaders.AUTHORIZATION, token));
	}

	private UUID campaign(Agency agency, String status, String title) {
		UUID id = CampaignTestData.campaign(jdbc, agency.organizationId(), status, today().plusDays(60));
		jdbc.update("UPDATE campaign SET title = ?, advertiser_org_id = ?, advertiser_name = ? WHERE id = ?", title, agency.brandId(),
				agency.brandName(), id);
		return id;
	}

	private UUID receivable(UUID campaign, Agency agency, String amount, LocalDate dueOn) {
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO receivable (id, campaign_id, leg, from_org_id, to_org_id, amount, due_on) "
				+ "VALUES (?, ?, 'BRAND_TO_AGENCY', ?, ?, CAST(? AS numeric), ?)", id, campaign, agency.brandId(), agency.organizationId(), amount, dueOn);
		return id;
	}

	private String statusOf(UUID receivable) {
		return jdbc.queryForObject("SELECT status FROM receivable WHERE id = ?", String.class, receivable);
	}

	private Agency agency(UserRole role) {
		String subject = UUID.randomUUID().toString();
		String name = "Agência " + suffix();
		String brandName = "Marca " + suffix();
		return transactions.execute(status -> {
			Organization agency = organizations.saveAndFlush(Organization.register(OrganizationType.AGENCY, name, TaxNumber.of(validTaxNumber("5")),
					EmailAddress.of("agencia." + suffix() + "@exemplo.pt")));
			User user = new User(agency.getId(), "Gestora da agência", EmailAddress.of(subject + "@exemplo.pt"), Set.of(role));
			user.linkIdentity(subject);
			users.saveAndFlush(user);
			Organization brand = organizations.saveAndFlush(Organization.registerAdvertiser(agency.getId(), brandName, TaxNumber.of(validTaxNumber("5")),
					EmailAddress.of("marca." + suffix() + "@exemplo.pt")));
			User brandUser = users.saveAndFlush(new User(brand.getId(), "Pessoa da marca", EmailAddress.of("marca." + suffix() + "@exemplo.pt"),
					Set.of(UserRole.ADVERTISER_USER)));
			return new Agency(agency.getId(), name, brand.getId(), brandName, brandUser.getId(), subject);
		});
	}

	private static LocalDate today() {
		return LocalDate.now(LISBON);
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

	private record Agency(UUID organizationId, String name, UUID brandId, String brandName, UUID brandUserId, String subject) {
	}

}

package com.br.backend.viamedia.payment;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.payment.entity.PayoutRequest;
import com.br.backend.viamedia.payment.repository.PayoutRequestRepository;
import com.br.backend.viamedia.payment.vo.StatusActor;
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
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes dos pagamentos a receber (T-04.04): prestações calculadas do plano da campanha, valor com IVA da frota e sem
 * IVA do independente isento, pedido com o recibo sem duplicar, reenvio depois da recusa, recusas com o motivo (IBAN,
 * campanha não ativa, prestação futura) e acesso só à própria conta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class PayoutRequestTests extends SecurityTestSupport {

	private static final String PAYOUTS = "/api/v1/payout-requests";

	private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Autowired
	PayoutRequestRepository payouts;

	@Test
	void theExemptIndependentSeesSeventyAndTheFleetEightySixTenPerCar() throws Exception {
		UUID campaign = monthlyCampaign("ACTIVE", "70.00");
		Account independent = account(OrganizationType.INDEPENDENT, UserRole.INDEPENDENT_DRIVER, "EXEMPT", true);
		Account fleet = account(OrganizationType.FLEET, UserRole.FLEET_MANAGER, null, true);
		CampaignTestData.participation(jdbc, campaign, independent.organizationId(), null, "ACTIVE");
		CampaignTestData.participation(jdbc, campaign, fleet.organizationId(), null, "ACTIVE");

		mvc.perform(get(PAYOUTS + "/eligibility").header(HttpHeaders.AUTHORIZATION, bearer(independent.subject())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].campaignId").value(campaign.toString()))
				.andExpect(jsonPath("$[0].eligible").value(true))
				.andExpect(jsonPath("$[0].reasons", hasSize(0)))
				.andExpect(jsonPath("$[0].installment").value(1))
				.andExpect(jsonPath("$[0].installments").value(3))
				.andExpect(jsonPath("$[0].nextAllowedAt").value(today().withDayOfMonth(1).toString()))
				.andExpect(jsonPath("$[0].estimatedAmount").value(70.00))
				.andExpect(jsonPath("$[0].vatAmount").value(0))
				.andExpect(jsonPath("$[0].payerName").value("Via Media, Lda."))
				.andExpect(jsonPath("$[0].lines", hasSize(1)));
		mvc.perform(get(PAYOUTS + "/eligibility").header(HttpHeaders.AUTHORIZATION, bearer(fleet.subject())))
				.andExpect(jsonPath("$[0].estimatedAmount").value(70.00))
				.andExpect(jsonPath("$[0].vatAmount").value(16.10));
	}

	@Test
	void requestsWithTheReceiptWithoutDuplicatingAndResendsAfterARejection() throws Exception {
		UUID campaign = monthlyCampaign("ACTIVE", "70.00");
		Account independent = account(OrganizationType.INDEPENDENT, UserRole.INDEPENDENT_DRIVER, "EXEMPT", true);
		CampaignTestData.participation(jdbc, campaign, independent.organizationId(), null, "ACTIVE");
		String finance = person(Set.of(UserRole.PLATFORM_FINANCE), user -> {
		});
		UUID financeId = jdbc.queryForObject("SELECT id FROM \"user\" WHERE external_subject = ?", UUID.class, finance);
		String token = bearer(independent.subject());
		UUID receipt = CampaignTestData.storedFile(jdbc, independent.userId());

		String id = com.jayway.jsonpath.JsonPath.read(request(campaign, receipt, token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("INVOICE_UPLOADED"))
				.andExpect(jsonPath("$.installment").value(1))
				.andExpect(jsonPath("$.amount").value(70.00))
				.andExpect(jsonPath("$.vatAmount").value(0))
				.andExpect(jsonPath("$.paidBy").value("VIA_MEDIA"))
				.andExpect(jsonPath("$.payerName").value("Via Media, Lda."))
				.andExpect(jsonPath("$.invoice.docType").value("FREELANCE_RECEIPT"))
				.andExpect(jsonPath("$.invoice.fileId").value(receipt.toString()))
				.andExpect(jsonPath("$.invoice.fileName").value("documento.pdf"))
				.andExpect(jsonPath("$.invoice.amount").value(70.00))
				.andExpect(jsonPath("$.lines", hasSize(1)))
				.andExpect(jsonPath("$.history", hasSize(3)))
				.andExpect(jsonPath("$.history[2].status").value("INVOICE_UPLOADED"))
				.andReturn().getResponse().getContentAsString(), "$.id");
		Integer notices = jdbc.queryForObject("SELECT count(*) FROM notification WHERE user_id = ? AND title = 'Recibo para conferir'", Integer.class, financeId);
		assertThat(notices).isEqualTo(1);

		request(campaign, receipt, token).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
		assertThat(payoutCount(independent)).isEqualTo(1);

		mvc.perform(get(PAYOUTS).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value(id));
		mvc.perform(get(PAYOUTS + "/eligibility").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$[0].installment").value(2))
				.andExpect(jsonPath("$[0].eligible").value(false))
				.andExpect(jsonPath("$[0].reasons[0]").value("A data desta prestação ainda não chegou."));
		request(campaign, CampaignTestData.storedFile(jdbc, independent.userId()), token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.detail").value("A data desta prestação ainda não chegou."));
		mvc.perform(get(PAYOUTS + "/campaigns").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].campaignId").value(campaign.toString()))
				.andExpect(jsonPath("$[0].receiveDone").value(false))
				.andExpect(jsonPath("$[0].payerName").value("Via Media, Lda."));

		jdbc.update("UPDATE payout_request SET status = 'AWAITING_INVOICE', rejection_reason = 'Valor errado.' WHERE id = ?::uuid", id);
		mvc.perform(get(PAYOUTS + "/eligibility").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$[0].installment").value(1))
				.andExpect(jsonPath("$[0].eligible").value(true));
		UUID corrected = CampaignTestData.storedFile(jdbc, independent.userId());
		request(campaign, corrected, token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.status").value("INVOICE_UPLOADED"))
				.andExpect(jsonPath("$.invoice.fileId").value(corrected.toString()));
		assertThat(payoutCount(independent)).isEqualTo(1);
	}

	@Test
	void aCarInstalledAfterTheRejectionDoesNotChangeTheResentReceipt() throws Exception {
		UUID campaign = monthlyCampaign("ACTIVE", "70.00");
		Account fleet = account(OrganizationType.FLEET, UserRole.FLEET_MANAGER, null, true);
		CampaignTestData.participation(jdbc, campaign, fleet.organizationId(), null, "ACTIVE");
		String token = bearer(fleet.subject());
		String id = com.jayway.jsonpath.JsonPath.read(request(campaign, CampaignTestData.storedFile(jdbc, fleet.userId()), token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.invoice.amount").value(86.10))
				.andReturn().getResponse().getContentAsString(), "$.id");
		UUID payoutId = UUID.fromString(id);
		transactions.executeWithoutResult(status -> {
			PayoutRequest payout = payouts.findById(payoutId).orElseThrow();
			payout.rejectInvoice(StatusActor.SYSTEM, "Número ilegível.");
			payouts.saveAndFlush(payout);
		});
		secondCar(campaign, fleet);

		mvc.perform(get(PAYOUTS + "/eligibility").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$[0].installment").value(1))
				.andExpect(jsonPath("$[0].estimatedAmount").value(70.00))
				.andExpect(jsonPath("$[0].vatAmount").value(16.10))
				.andExpect(jsonPath("$[0].lines", hasSize(1)));
		request(campaign, CampaignTestData.storedFile(jdbc, fleet.userId()), token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.amount").value(70.00))
				.andExpect(jsonPath("$.invoice.amount").value(86.10))
				.andExpect(jsonPath("$.lines", hasSize(1)));
		transactions.executeWithoutResult(status -> {
			PayoutRequest payout = payouts.findById(payoutId).orElseThrow();
			payout.validateInvoice(StatusActor.SYSTEM);
			payouts.saveAndFlush(payout);
		});
		assertThat(jdbc.queryForObject("SELECT status FROM payout_request WHERE id = ?", String.class, payoutId)).isEqualTo("INVOICE_VALID");
	}

	@Test
	void statusesSavedAtTheSameInstantKeepTheirOrderInTheTimeline() throws Exception {
		UUID campaign = monthlyCampaign("ACTIVE", "70.00");
		Account independent = account(OrganizationType.INDEPENDENT, UserRole.INDEPENDENT_DRIVER, "EXEMPT", true);
		CampaignTestData.participation(jdbc, campaign, independent.organizationId(), null, "ACTIVE");
		String token = bearer(independent.subject());
		request(campaign, CampaignTestData.storedFile(jdbc, independent.userId()), token).andExpect(status().isOk());
		jdbc.update("UPDATE payout_status_change psc SET created_at = '2027-01-04T10:00:00Z', id = gen_random_uuid() "
				+ "FROM payout_request por WHERE por.id = psc.payout_id AND por.beneficiary_org_id = ?", independent.organizationId());

		for (int attempt = 0; attempt < 5; attempt++) {
			mvc.perform(get(PAYOUTS).header(HttpHeaders.AUTHORIZATION, token))
					.andExpect(jsonPath("$[0].history[0].status").value("REQUESTED"))
					.andExpect(jsonPath("$[0].history[1].status").value("AWAITING_INVOICE"))
					.andExpect(jsonPath("$[0].history[2].status").value("INVOICE_UPLOADED"));
		}
	}

	@Test
	void refusesWithTheReason() throws Exception {
		Account withoutIban = account(OrganizationType.FLEET, UserRole.FLEET_MANAGER, null, false);
		UUID active = monthlyCampaign("ACTIVE", "70.00");
		CampaignTestData.participation(jdbc, active, withoutIban.organizationId(), null, "ACTIVE");
		request(active, CampaignTestData.storedFile(jdbc, withoutIban.userId()), bearer(withoutIban.subject()))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Falta o IBAN validado pela Via Media."));

		Account fleet = account(OrganizationType.FLEET, UserRole.FLEET_MANAGER, null, true);
		String token = bearer(fleet.subject());
		UUID open = monthlyCampaign("OPEN", "70.00");
		CampaignTestData.participation(jdbc, open, fleet.organizationId(), null, "INSTALLED");
		request(open, CampaignTestData.storedFile(jdbc, fleet.userId()), token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("A campanha ainda não está ativa."));

		UUID future = CampaignTestData.campaign(jdbc, agency(), "ACTIVE", today().plusDays(40));
		jdbc.update("UPDATE campaign SET payment_date = ? WHERE id = ?", today().plusDays(5), future);
		CampaignTestData.participation(jdbc, future, fleet.organizationId(), null, "ACTIVE");
		request(future, CampaignTestData.storedFile(jdbc, fleet.userId()), token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("A data desta prestação ainda não chegou."));

		mvc.perform(post(PAYOUTS).header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.campaignId").value("Escolha a campanha."))
				.andExpect(jsonPath("$.fields.invoiceFileId").value("Anexe o recibo verde ou a fatura-recibo."))
				.andExpect(jsonPath("$.fields.invoiceNumber").value("Indique o número do recibo."));
		assertThat(payoutCount(fleet)).isZero();
	}

	@Test
	void onlyTheOwnAccountReachesItsPayments() throws Exception {
		UUID campaign = monthlyCampaign("ACTIVE", "70.00");
		Account owner = account(OrganizationType.FLEET, UserRole.FLEET_MANAGER, null, true);
		CampaignTestData.participation(jdbc, campaign, owner.organizationId(), null, "ACTIVE");
		request(campaign, CampaignTestData.storedFile(jdbc, owner.userId()), bearer(owner.subject())).andExpect(status().isOk());
		Account other = account(OrganizationType.FLEET, UserRole.FLEET_MANAGER, null, true);
		String otherToken = bearer(other.subject());

		mvc.perform(get(PAYOUTS).header(HttpHeaders.AUTHORIZATION, otherToken)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get(PAYOUTS + "/eligibility").header(HttpHeaders.AUTHORIZATION, otherToken)).andExpect(jsonPath("$", hasSize(0)));
		request(campaign, CampaignTestData.storedFile(jdbc, other.userId()), otherToken)
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("not_found"));

		UUID secondCampaign = monthlyCampaign("ACTIVE", "70.00");
		CampaignTestData.participation(jdbc, secondCampaign, other.organizationId(), null, "ACTIVE");
		request(secondCampaign, CampaignTestData.storedFile(jdbc, owner.userId()), otherToken).andExpect(status().isNotFound());

		String agency = bearer(person(Set.of(UserRole.AGENCY_ADMIN), user -> {
		}));
		mvc.perform(get(PAYOUTS).header(HttpHeaders.AUTHORIZATION, agency))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("forbidden"));
		mvc.perform(get(PAYOUTS)).andExpect(status().isUnauthorized());
		assertThat(payoutCount(other)).isZero();
	}

	private ResultActions request(UUID campaign, UUID receipt, String token) throws Exception {
		return mvc.perform(post(PAYOUTS).header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
				.content("{\"campaignId\": \"" + campaign + "\", \"invoiceFileId\": \"" + receipt + "\", \"invoiceNumber\": \"FR 2026/" + suffix() + "\"}"));
	}

	private UUID monthlyCampaign(String status, String monthly) {
		LocalDate startsOn = today().withDayOfMonth(1).minusMonths(1);
		UUID id = CampaignTestData.campaign(jdbc, agency(), status, startsOn.plusDays(119));
		jdbc.update("UPDATE campaign SET starts_on = ?, ends_on = ?, installation_date = ?, payment_plan_kind = 'MONTHLY', payment_date = NULL, "
				+ "payment_day = 1, monthly_amount = CAST(? AS numeric) WHERE id = ?", startsOn, startsOn.plusDays(89), startsOn, monthly, id);
		return id;
	}

	private void secondCar(UUID campaign, Account fleet) {
		UUID vehicle = UUID.randomUUID();
		String plate = "ZZ-" + String.format("%02d", ThreadLocalRandom.current().nextInt(100)) + "-" + (char) ('A' + ThreadLocalRandom.current().nextInt(26))
				+ (char) ('A' + ThreadLocalRandom.current().nextInt(26));
		jdbc.update("INSERT INTO vehicle (id, owner_org_id, plate, brand, model, manufacture_year, body_type, district, municipality) "
				+ "VALUES (?, ?, ?, 'Toyota', 'Yaris', 2023, 'SEDAN', 'Lisboa', 'Lisboa')", vehicle, fleet.organizationId(), plate);
		jdbc.update("INSERT INTO campaign_vehicle (id, campaign_id, offer_id, organization_id, vehicle_id, plate, vehicle_label, category, zone_id, driver_id, "
				+ "status, status_changed_at, damage_policy, slot_date, slot_time, slot_location, booked_from, booked_to) "
				+ "SELECT ?, cvh.campaign_id, cvh.offer_id, cvh.organization_id, ?, ?, 'Toyota Yaris', cvh.category, cvh.zone_id, NULL, 'ACTIVE', now(), "
				+ "cvh.damage_policy, cvh.slot_date, cvh.slot_time, cvh.slot_location, cvh.booked_from, cvh.booked_to "
				+ "FROM campaign_vehicle cvh WHERE cvh.campaign_id = ? AND cvh.organization_id = ? LIMIT 1",
				UUID.randomUUID(), vehicle, plate, campaign, fleet.organizationId());
	}

	private Integer payoutCount(Account account) {
		return jdbc.queryForObject("SELECT count(*) FROM payout_request WHERE beneficiary_org_id = ?", Integer.class, account.organizationId());
	}

	private UUID agency() {
		return transactions.execute(status -> organizations.saveAndFlush(Organization.register(OrganizationType.AGENCY, "Agência " + suffix(),
				TaxNumber.of(validTaxNumber("5")), EmailAddress.of("agencia." + suffix() + "@exemplo.pt"))).getId());
	}

	private Account account(OrganizationType type, UserRole role, String vatRegime, boolean iban) {
		String subject = UUID.randomUUID().toString();
		Account account = transactions.execute(status -> {
			Organization organization = organizations.saveAndFlush(Organization.register(type, "Conta " + suffix(), TaxNumber.of(validTaxNumber("5")),
					EmailAddress.of("conta." + suffix() + "@exemplo.pt")));
			User user = new User(organization.getId(), "Pessoa da conta", EmailAddress.of(subject + "@exemplo.pt"), Set.of(role));
			user.linkIdentity(subject);
			return new Account(organization.getId(), users.saveAndFlush(user).getId(), subject);
		});
		jdbc.update("UPDATE organization SET vat_regime = ? WHERE id = ?", vatRegime, account.organizationId());
		if (iban) {
			jdbc.update("UPDATE organization SET iban = 'PT50000201231234567890154' WHERE id = ?", account.organizationId());
		}
		return account;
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

	private record Account(UUID organizationId, UUID userId, String subject) {
	}

}

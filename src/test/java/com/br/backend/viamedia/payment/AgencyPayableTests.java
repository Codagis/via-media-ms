package com.br.backend.viamedia.payment;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.payment.service.AgencyPayableService;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.support.CampaignTestData;
import com.br.backend.viamedia.support.SecurityTestSupport;
import com.jayway.jsonpath.JsonPath;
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
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pagamentos a pagar da agência (T-02.10).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class AgencyPayableTests extends SecurityTestSupport {

	private static final String AGENCY = "/api/v1/agency";

	private static final String PAYOUTS = "/api/v1/payout-requests";

	private static final String IBAN = "PT50000201231234567890154";

	private static final String PROFESSIONAL_PLAN = "01930000-0000-7000-8000-000000000102";

	private static final String BASIC_PLAN = "01930000-0000-7000-8000-000000000101";

	private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	AgencyPayableService payables;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void theAgencysPaymentLeavesTheParticipantsOfThatInstallmentReadyToPay() throws Exception {
		Account agency = account(OrganizationType.AGENCY, UserRole.AGENCY_ADMIN, null, true);
		UUID campaign = monthlyCampaign(agency, "VIA_MEDIA");
		Account independent = account(OrganizationType.INDEPENDENT, UserRole.INDEPENDENT_DRIVER, "EXEMPT", true);
		Account fleet = account(OrganizationType.FLEET, UserRole.FLEET_MANAGER, null, true);
		CampaignTestData.participation(jdbc, campaign, independent.organizationId(), null, "ACTIVE");
		CampaignTestData.participation(jdbc, campaign, fleet.organizationId(), null, "ACTIVE");
		String finance = person(Set.of(UserRole.PLATFORM_FINANCE), user -> {
		});
		UUID financeId = jdbc.queryForObject("SELECT id FROM \"user\" WHERE external_subject = ?", UUID.class, finance);

		payables.generate();
		payables.generate();
		assertThat(count("SELECT count(*) FROM receivable WHERE campaign_id = ? AND leg = 'AGENCY_TO_PLATFORM'", campaign)).isEqualTo(3);
		assertThat(count("SELECT count(*) FROM plan_charge WHERE campaign_id = ?", campaign)).isEqualTo(3);

		String token = bearer(agency.subject());
		String installment = JsonPath.read(mvc.perform(get(AGENCY + "/payments").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.toPlatform", hasSize(3)))
				.andExpect(jsonPath("$.toPlatform[0].installment").value(1))
				.andExpect(jsonPath("$.toPlatform[0].amount").value(156.10))
				.andExpect(jsonPath("$.toPlatform[0].dueOn").value(today().withDayOfMonth(1).toString()))
				.andExpect(jsonPath("$.toPlatform[0].toName").value("Via Media"))
				.andExpect(jsonPath("$.planCharges", hasSize(3)))
				.andExpect(jsonPath("$.planCharges[0].planName").value("Profissional"))
				.andExpect(jsonPath("$.planCharges[0].vehicles").value(2))
				.andExpect(jsonPath("$.planCharges[0].months").value(1))
				.andExpect(jsonPath("$.planCharges[0].amount").value(10.00))
				.andExpect(jsonPath("$.planCharges[0].status").value("PENDING"))
				.andExpect(jsonPath("$.direct", hasSize(0)))
				.andExpect(jsonPath("$.campaigns[0].payDone").value(false))
				.andReturn().getResponse().getContentAsString(), "$.toPlatform[0].id");

		UUID before = payoutOf(campaign, independent, CampaignTestData.storedFile(jdbc, independent.userId()));
		assertThat(fundsReceived(before)).isFalse();

		markPlatformPaid(installment, "{}", token)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.proofFileId").value("Anexe o comprovativo da transferência."));
		UUID proof = CampaignTestData.storedFile(jdbc, agency.userId());
		markPlatformPaid(installment, "{\"proofFileId\": \"" + proof + "\"}", token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PAID"))
				.andExpect(jsonPath("$.proofName").value("documento.pdf"))
				.andExpect(jsonPath("$.declaredPaidAt").isNotEmpty());
		markPlatformPaid(installment, "{\"proofFileId\": \"" + proof + "\"}", token).andExpect(status().isOk());
		assertThat(fundsReceived(before)).isTrue();
		assertThat(count("SELECT count(*) FROM notification WHERE user_id = ? AND title = 'Pagamento recebido'", financeId)).isEqualTo(1);

		UUID after = payoutOf(campaign, fleet, CampaignTestData.storedFile(jdbc, fleet.userId()));
		assertThat(fundsReceived(after)).isTrue();
		assertThat(statusOf("receivable", UUID.fromString(installment))).isEqualTo("PAID");

		UUID second = jdbc.queryForObject("SELECT id FROM receivable WHERE campaign_id = ? AND leg = 'AGENCY_TO_PLATFORM' AND installment = 2", UUID.class,
				campaign);
		batchPaid("{\"ids\": [\"" + second + "\"]}", token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.proofFileId").value("Anexe o comprovativo da transferência à Via Media."));
		batchPaid("{\"ids\": [\"" + second + "\"], \"proofFileId\": \"" + CampaignTestData.storedFile(jdbc, agency.userId()) + "\"}", token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.count").value(1));
		assertThat(statusOf("receivable", second)).isEqualTo("PAID");
	}

	@Test
	void theAgencyPaysThePlanInvoiceWithTheProofAndIsRemindedOfWhatIsDue() throws Exception {
		Account agency = account(OrganizationType.AGENCY, UserRole.AGENCY_ADMIN, null, true);
		UUID campaign = monthlyCampaign(agency, "VIA_MEDIA");
		Account fleet = account(OrganizationType.FLEET, UserRole.FLEET_MANAGER, null, true);
		CampaignTestData.participation(jdbc, campaign, fleet.organizationId(), null, "ACTIVE");
		payables.generate();
		jdbc.update("UPDATE plan_charge SET due_on = ? WHERE campaign_id = ? AND installment = 2", today().plusDays(2), campaign);
		jdbc.update("UPDATE plan_charge SET due_on = ? WHERE campaign_id = ? AND installment = 1", today().minusDays(3), campaign);
		jdbc.update("UPDATE receivable SET due_on = ? WHERE campaign_id = ? AND installment = 1", today(), campaign);
		jdbc.update("UPDATE receivable SET due_on = ? WHERE campaign_id = ? AND installment > 1", today().plusDays(20), campaign);

		payables.remind();
		payables.remind();
		assertThat(count("SELECT count(*) FROM notification WHERE user_id = ? AND title = 'Fatura do plano em atraso'", agency.userId())).isEqualTo(1);
		assertThat(count("SELECT count(*) FROM notification WHERE user_id = ? AND title = 'Fatura do plano em breve'", agency.userId())).isEqualTo(1);
		assertThat(count("SELECT count(*) FROM notification WHERE user_id = ? AND title = 'Pagamento à Via Media vence hoje'", agency.userId()))
				.isEqualTo(1);

		UUID charge = jdbc.queryForObject("SELECT id FROM plan_charge WHERE campaign_id = ? AND installment = 1", UUID.class, campaign);
		String token = bearer(agency.subject());
		mvc.perform(get(AGENCY + "/payments").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.planCharges[0].id").value(charge.toString()))
				.andExpect(jsonPath("$.planCharges[0].overdue").value(true))
				.andExpect(jsonPath("$.planCharges[0].amount").value(5.00));
		UUID proof = CampaignTestData.storedFile(jdbc, agency.userId());
		mvc.perform(post(AGENCY + "/plan-charges/" + charge + "/mark-paid").header(HttpHeaders.AUTHORIZATION, token)
						.contentType(MediaType.APPLICATION_JSON).content("{\"proofFileId\": \"" + proof + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PAID"))
				.andExpect(jsonPath("$.overdue").value(false))
				.andExpect(jsonPath("$.proofFileId").value(proof.toString()))
				.andExpect(jsonPath("$.proofName").value("documento.pdf"));
		mvc.perform(get("/api/v1/files/" + proof).header(HttpHeaders.AUTHORIZATION, bearer(colleague(agency)))).andExpect(status().isOk());

		Account other = account(OrganizationType.AGENCY, UserRole.AGENCY_ADMIN, null, true);
		mvc.perform(post(AGENCY + "/plan-charges/" + charge + "/mark-paid").header(HttpHeaders.AUTHORIZATION, bearer(other.subject()))
						.contentType(MediaType.APPLICATION_JSON).content("{\"proofFileId\": \"" + CampaignTestData.storedFile(jdbc, other.userId()) + "\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("not_found"));
	}

	@Test
	void inThePlatformOnlyPackageTheAgencyChecksRejectsAndPaysTheReceiptsItself() throws Exception {
		Account agency = account(OrganizationType.AGENCY, UserRole.AGENCY_ADMIN, null, true);
		UUID campaign = monthlyCampaign(agency, "AGENCY");
		Account fleet = account(OrganizationType.FLEET, UserRole.FLEET_MANAGER, null, true);
		UUID driver = transactions.execute(status -> users.saveAndFlush(new User(fleet.organizationId(), "Motorista Secreto",
				EmailAddress.of("motorista." + suffix() + "@exemplo.pt"), Set.of(UserRole.FLEET_DRIVER))).getId());
		CampaignTestData.participation(jdbc, campaign, fleet.organizationId(), driver, "ACTIVE");
		UUID payout = payoutOf(campaign, fleet, CampaignTestData.storedFile(jdbc, fleet.userId()));
		String token = bearer(agency.subject());

		mvc.perform(get(AGENCY + "/payments").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.toPlatform", hasSize(0)))
				.andExpect(jsonPath("$.direct", hasSize(1)))
				.andExpect(jsonPath("$.direct[0].campaignId").value(campaign.toString()))
				.andExpect(jsonPath("$.direct[0].lines[0].orgId").value(fleet.organizationId().toString()))
				.andExpect(jsonPath("$.direct[0].lines[0].type").value("FLEET"))
				.andExpect(jsonPath("$.direct[0].lines[0].iban").value(IBAN))
				.andExpect(jsonPath("$.direct[0].lines[0].vehicles").value(1))
				.andExpect(jsonPath("$.direct[0].lines[0].amountPerMonth").value(70.00))
				.andExpect(jsonPath("$.direct[0].lines[0].vatAmount").value(16.10))
				.andExpect(jsonPath("$.direct[0].lines[0].nextPaymentOn").value(today().withDayOfMonth(1).plusMonths(1).toString()))
				.andExpect(jsonPath("$.direct[0].lines[0].request.id").value(payout.toString()))
				.andExpect(jsonPath("$.direct[0].lines[0].request.lines[0].driverName").value(nullValue()))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("Motorista Secreto"))));
		mvc.perform(get(AGENCY + "/receipts").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].paidBy").value("AGENCY"))
				.andExpect(jsonPath("$[0].invoice.fileName").value("documento.pdf"));
		UUID receipt = jdbc.queryForObject("SELECT invoice_file_id FROM payout_request WHERE id = ?", UUID.class, payout);
		mvc.perform(get("/api/v1/files/" + receipt).header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isOk());

		decide(payout, "{\"decision\": \"REJECT\"}", token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.fields.note").value("Indique o motivo da recusa."));
		decide(payout, "{}", token)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.decision").value("Escolha a decisão."));
		decide(payout, "{\"decision\": \"REJECT\", \"note\": \"Falta o NIF de quem paga.\"}", token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("AWAITING_INVOICE"))
				.andExpect(jsonPath("$.rejectionReason").value("Falta o NIF de quem paga."));
		assertThat(count("SELECT count(*) FROM notification WHERE user_id = ? AND title = 'Recibo recusado'", fleet.userId())).isEqualTo(1);
		decide(payout, "{\"decision\": \"OK\"}", token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("O participante ainda não enviou o recibo."));

		assertThat(payoutOf(campaign, fleet, CampaignTestData.storedFile(jdbc, fleet.userId()))).isEqualTo(payout);
		decide(payout, "{\"decision\": \"OK\"}", token).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
		decide(payout, "{\"decision\": \"OK\"}", token).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
		assertThat(count("SELECT count(*) FROM notification WHERE user_id = ? AND title = 'Recibo aceite'", fleet.userId())).isEqualTo(1);

		UUID proof = CampaignTestData.storedFile(jdbc, agency.userId());
		String batch = "{\"ids\": [\"" + payout + "\"], \"proofFileId\": \"" + proof + "\"}";
		batchPaid(batch, token).andExpect(status().isOk()).andExpect(jsonPath("$.count").value(1));
		batchPaid(batch, token).andExpect(status().isOk()).andExpect(jsonPath("$.count").value(1));
		assertThat(statusOf("payout_request", payout)).isEqualTo("PAID");
		assertThat(count("SELECT count(*) FROM notification WHERE user_id = ? AND title = 'Pagamento feito'", fleet.userId())).isEqualTo(1);
		mvc.perform(get("/api/v1/files/" + proof).header(HttpHeaders.AUTHORIZATION, bearer(fleet.subject()))).andExpect(status().isOk());
		mvc.perform(get(PAYOUTS).header(HttpHeaders.AUTHORIZATION, bearer(fleet.subject())))
				.andExpect(jsonPath("$[0].status").value("PAID"))
				.andExpect(jsonPath("$[0].paidProofName").value("documento.pdf"));
	}

	@Test
	void theSepaFileHasOneTransferPerSelectedReceiptAndCountsAsPaid() throws Exception {
		Account agency = account(OrganizationType.AGENCY, UserRole.AGENCY_ADMIN, null, true);
		jdbc.update("UPDATE organization SET plan_id = ?::uuid WHERE id = ?", PROFESSIONAL_PLAN, agency.organizationId());
		UUID campaign = monthlyCampaign(agency, "AGENCY");
		String token = bearer(agency.subject());
		List<UUID> selected = new java.util.ArrayList<>();
		for (int participant = 0; participant < 3; participant++) {
			Account fleet = account(OrganizationType.FLEET, UserRole.FLEET_MANAGER, null, true);
			CampaignTestData.participation(jdbc, campaign, fleet.organizationId(), null, "ACTIVE");
			UUID payout = payoutOf(campaign, fleet, CampaignTestData.storedFile(jdbc, fleet.userId()));
			decide(payout, "{\"decision\": \"OK\"}", token).andExpect(status().isOk());
			selected.add(payout);
		}
		String ids = String.join(",", selected.stream().map(UUID::toString).toList());

		String xml = mvc.perform(get(AGENCY + "/payment-file").param("ids", ids).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString(".xml")))
				.andReturn().getResponse().getContentAsString();
		assertThat(xml).contains("urn:iso:std:iso:20022:tech:xsd:pain.001.001.03");
		assertThat(xml).contains("<NbOfTxs>3</NbOfTxs>").contains("<CtrlSum>258.30</CtrlSum>");
		assertThat(xml.split("<CdtTrfTxInf>", -1)).hasSize(4);
		assertThat(xml.split("<IBAN>" + IBAN + "</IBAN>", -1)).hasSize(5);
		assertThat(xml).contains("<InstdAmt Ccy=\"EUR\">86.10</InstdAmt>");
		selected.forEach(payout -> assertThat(statusOf("payout_request", payout)).isEqualTo("PAID"));
		assertThat(count("SELECT count(DISTINCT batch_id) FROM payout_request WHERE campaign_id = ?", campaign)).isEqualTo(1);

		String again = mvc.perform(get(AGENCY + "/payment-file").param("ids", ids).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		assertThat(again).isEqualTo(xml);
		assertThat(count("SELECT count(*) FROM payment_batch WHERE payer_org_id = ?", agency.organizationId())).isEqualTo(1);
		mvc.perform(get(AGENCY + "/payment-file").param("ids", selected.get(0).toString()).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.detail").value(containsString("já está paga")));
		assertThat(count("SELECT count(*) FROM payment_batch WHERE payer_org_id = ?", agency.organizationId())).isEqualTo(1);

		jdbc.update("UPDATE organization SET plan_id = ?::uuid WHERE id = ?", BASIC_PLAN, agency.organizationId());
		mvc.perform(get(AGENCY + "/payment-file").param("ids", ids).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.detail").value("Os pagamentos em lote não estão incluídos no seu plano."));
	}

	@Test
	void onlyTheAdminOfTheAgencyThatPaysReachesThesePayments() throws Exception {
		Account agency = account(OrganizationType.AGENCY, UserRole.AGENCY_ADMIN, null, true);
		UUID campaign = monthlyCampaign(agency, "AGENCY");
		Account fleet = account(OrganizationType.FLEET, UserRole.FLEET_MANAGER, null, true);
		CampaignTestData.participation(jdbc, campaign, fleet.organizationId(), null, "ACTIVE");
		UUID payout = payoutOf(campaign, fleet, CampaignTestData.storedFile(jdbc, fleet.userId()));
		Account other = account(OrganizationType.AGENCY, UserRole.AGENCY_ADMIN, null, true);
		jdbc.update("UPDATE organization SET plan_id = ?::uuid WHERE id = ?", PROFESSIONAL_PLAN, other.organizationId());
		String otherToken = bearer(other.subject());

		decide(payout, "{\"decision\": \"OK\"}", otherToken).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("not_found"));
		batchPaid("{\"ids\": [\"" + payout + "\"]}", otherToken).andExpect(status().isNotFound());
		mvc.perform(get(AGENCY + "/payment-file").param("ids", payout.toString()).header(HttpHeaders.AUTHORIZATION, otherToken))
				.andExpect(status().isNotFound());
		markPlatformPaid(UUID.randomUUID().toString(), "{\"proofFileId\": \"" + UUID.randomUUID() + "\"}", otherToken).andExpect(status().isNotFound());
		mvc.perform(get(AGENCY + "/receipts").header(HttpHeaders.AUTHORIZATION, otherToken)).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get(AGENCY + "/payments").header(HttpHeaders.AUTHORIZATION, otherToken)).andExpect(jsonPath("$.direct", hasSize(0)));
		UUID receipt = jdbc.queryForObject("SELECT invoice_file_id FROM payout_request WHERE id = ?", UUID.class, payout);
		mvc.perform(get("/api/v1/files/" + receipt).header(HttpHeaders.AUTHORIZATION, otherToken)).andExpect(status().isNotFound());
		batchPaid("{\"ids\": []}", bearer(agency.subject()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.ids").value("Escolha pelo menos um pagamento."));

		Account user = account(OrganizationType.AGENCY, UserRole.AGENCY_USER, null, true);
		mvc.perform(get(AGENCY + "/receipts").header(HttpHeaders.AUTHORIZATION, bearer(user.subject())))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("forbidden"));
		decide(payout, "{\"decision\": \"OK\"}", bearer(fleet.subject())).andExpect(status().isForbidden());
		mvc.perform(get(AGENCY + "/receipts")).andExpect(status().isUnauthorized());
		assertThat(statusOf("payout_request", payout)).isEqualTo("INVOICE_UPLOADED");
	}

	private ResultActions markPlatformPaid(String installment, String body, String token) throws Exception {
		return mvc.perform(post(AGENCY + "/platform-payments/" + installment + "/mark-paid").header(HttpHeaders.AUTHORIZATION, token)
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions decide(UUID payout, String body, String token) throws Exception {
		return mvc.perform(post(AGENCY + "/payments/" + payout + "/decision").header(HttpHeaders.AUTHORIZATION, token)
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions batchPaid(String body, String token) throws Exception {
		return mvc.perform(post(AGENCY + "/payments/batch-paid").header(HttpHeaders.AUTHORIZATION, token)
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private UUID payoutOf(UUID campaign, Account participant, UUID receipt) throws Exception {
		String response = mvc.perform(post(PAYOUTS).header(HttpHeaders.AUTHORIZATION, bearer(participant.subject())).contentType(MediaType.APPLICATION_JSON)
						.content("{\"campaignId\": \"" + campaign + "\", \"invoiceFileId\": \"" + receipt + "\", \"invoiceNumber\": \"FR 2026/" + suffix() + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return UUID.fromString(JsonPath.read(response, "$.id"));
	}

	private UUID monthlyCampaign(Account agency, String paymentBy) {
		LocalDate startsOn = today().withDayOfMonth(1).minusMonths(1);
		UUID id = CampaignTestData.campaign(jdbc, agency.organizationId(), "ACTIVE", startsOn.plusDays(119));
		jdbc.update("UPDATE campaign SET starts_on = ?, ends_on = ?, installation_date = ?, payment_plan_kind = 'MONTHLY', payment_date = NULL, "
						+ "payment_day = 1, monthly_amount = 70, payment_by = ?, plan_name = 'Profissional', plan_fee_per_vehicle = 5, title = ? WHERE id = ?",
				startsOn, startsOn.plusDays(89), startsOn, paymentBy, "Campanha " + suffix(), id);
		return id;
	}

	private boolean fundsReceived(UUID payout) {
		return Boolean.TRUE.equals(jdbc.queryForObject("SELECT funds_received FROM payout_request WHERE id = ?", Boolean.class, payout));
	}

	private String statusOf(String table, UUID id) {
		return jdbc.queryForObject("SELECT status FROM " + table + " WHERE id = ?", String.class, id);
	}

	private Integer count(String sql, Object... args) {
		return jdbc.queryForObject(sql, Integer.class, args);
	}

	private String colleague(Account agency) {
		String subject = UUID.randomUUID().toString();
		transactions.executeWithoutResult(status -> {
			User user = new User(agency.organizationId(), "Outra gestora", EmailAddress.of(subject + "@exemplo.pt"), Set.of(UserRole.AGENCY_ADMIN));
			user.linkIdentity(subject);
			users.saveAndFlush(user);
		});
		return subject;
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
			jdbc.update("UPDATE organization SET iban = ? WHERE id = ?", IBAN, account.organizationId());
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

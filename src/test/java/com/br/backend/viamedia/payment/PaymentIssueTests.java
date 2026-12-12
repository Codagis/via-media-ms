package com.br.backend.viamedia.payment;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.support.CampaignTestData;
import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.sql.Date;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes dos problemas com pagamentos (T-01.03): quem recebe abre o problema e quem paga é avisado e responde
 * ({@code ANSWERED}); o pedido de ajuda deixa o problema {@code ESCALATED} e visível ao Financeiro da Via Media, que
 * decide com nota; o repasse da frota ao motorista; a Via Media como parte; os filtros; e os erros (pagamento por
 * pagar, motivo, descrição, duplicado, mensagem vazia, já resolvido) e o acesso negado (outra conta e papéis sem
 * acesso).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class PaymentIssueTests extends SecurityTestSupport {

	private static final String ISSUES = "/api/v1/payment-issues";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void openedIssueNotifiesThePayerWhoAnswers() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN));
		Account fleet = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER));
		UUID payout = payout(agency, fleet.organizationId(), "PAID");

		report(fleet, "PAYOUT", payout, "NOT_RECEIVED", "O dinheiro não chegou à conta.")
				.andExpect(status().isCreated())
				.andExpect(header().string(HttpHeaders.LOCATION, ISSUES + "/PAYOUT/" + payout))
				.andExpect(jsonPath("$.issue.status").value("OPEN"))
				.andExpect(jsonPath("$.issue.me").value("REPORTER"))
				.andExpect(jsonPath("$.issue.openedBy").value("REPORTER"))
				.andExpect(jsonPath("$.issue.platformIsParty").value(false))
				.andExpect(jsonPath("$.issue.title").value("Prestação 1"))
				.andExpect(jsonPath("$.issue.amount").value(123.0))
				.andExpect(jsonPath("$.issue.receiverName").value(fleet.name()))
				.andExpect(jsonPath("$.issue.payerName").value(agency.name()))
				.andExpect(jsonPath("$.messages[0].text").value("O dinheiro não chegou à conta."))
				.andExpect(jsonPath("$.messages[0].side").value("REPORTER"));

		assertThat(jdbc.queryForObject("SELECT link FROM notification WHERE user_id = ?", String.class, agency.userId()))
				.isEqualTo("/agency/problems/PAYOUT/" + payout);
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE user_id = ?", Long.class, fleet.userId())).isZero();

		mvc.perform(get(ISSUES).header(HttpHeaders.AUTHORIZATION, bearer(agency.subject())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].id").value(payout.toString()))
				.andExpect(jsonPath("$.content[0].me").value("PAYER"));

		message(agency, "PAYOUT", payout, "{\"text\":\"Foi pago ontem, veja o comprovativo.\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.issue.status").value("ANSWERED"))
				.andExpect(jsonPath("$.messages.length()").value(2))
				.andExpect(jsonPath("$.messages[1].side").value("PAYER"));
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE user_id = ?", Long.class, fleet.userId())).isEqualTo(1);

		message(fleet, "PAYOUT", payout, "{\"text\":\"Obrigado, vou confirmar.\"}")
				.andExpect(jsonPath("$.issue.status").value("ANSWERED"));
	}

	@Test
	void askingForHelpEscalatesAndViaMediaDecidesWithANote() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN));
		Account fleet = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER));
		UUID payout = payout(agency, fleet.organizationId(), "PAID");
		report(fleet, "PAYOUT", payout, "WRONG_AMOUNT", null).andExpect(status().isCreated());
		String finance = person(Set.of(UserRole.PLATFORM_FINANCE), user -> {
		});
		String financeToken = bearer(finance, withSecondFactor());

		mvc.perform(get(ISSUES + "/PAYOUT/{id}", payout).header(HttpHeaders.AUTHORIZATION, financeToken)).andExpect(status().isNotFound());

		mvc.perform(post(ISSUES + "/PAYOUT/{id}/escalate", payout).header(HttpHeaders.AUTHORIZATION, bearer(fleet.subject()))
						.contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"Faltam 20 euros.\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.issue.status").value("ESCALATED"))
				.andExpect(jsonPath("$.issue.escalatedAt").exists())
				.andExpect(jsonPath("$.messages[0].event").value("ESCALATED"))
				.andExpect(jsonPath("$.messages[0].text").value("Pediu ajuda à Via Media: Faltam 20 euros."));
		mvc.perform(post(ISSUES + "/PAYOUT/{id}/escalate", payout).header(HttpHeaders.AUTHORIZATION, bearer(agency.subject())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("A Via Media já foi chamada a ajudar."));
		assertThat(jdbc.queryForObject("SELECT link FROM notification WHERE user_id = ?", String.class, userId(finance)))
				.isEqualTo("/admin/problems/PAYOUT/" + payout);

		mvc.perform(get(ISSUES).param("resolved", "false").header(HttpHeaders.AUTHORIZATION, financeToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[?(@.id == '" + payout + "')].me").value("PLATFORM"));

		mvc.perform(post(ISSUES + "/PAYOUT/{id}/resolve", payout).header(HttpHeaders.AUTHORIZATION, financeToken))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.note").value("Escreva a nota com a decisão da Via Media."));
		mvc.perform(post(ISSUES + "/PAYOUT/{id}/resolve", payout).header(HttpHeaders.AUTHORIZATION, financeToken)
						.contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"A agência transfere a diferença.\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.issue.status").value("RESOLVED"))
				.andExpect(jsonPath("$.issue.resolutionNote").value("A agência transfere a diferença."))
				.andExpect(jsonPath("$.issue.resolvedByName").value("Pessoa de teste"));
		mvc.perform(post(ISSUES + "/PAYOUT/{id}/resolve", payout).header(HttpHeaders.AUTHORIZATION, bearer(fleet.subject())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Este problema já está resolvido."));
		message(agency, "PAYOUT", payout, "{\"text\":\"Mais uma coisa.\"}").andExpect(status().isConflict());

		mvc.perform(get(ISSUES).param("resolved", "true").param("kind", "PAYOUT").header(HttpHeaders.AUTHORIZATION, bearer(fleet.subject())))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].status").value("RESOLVED"));
		mvc.perform(get(ISSUES).param("resolved", "false").header(HttpHeaders.AUTHORIZATION, bearer(fleet.subject())))
				.andExpect(jsonPath("$.totalElements").value(0));
		mvc.perform(get(ISSUES).param("kind", "REPASSE").header(HttpHeaders.AUTHORIZATION, bearer(fleet.subject())))
				.andExpect(jsonPath("$.totalElements").value(0));

		report(fleet, "PAYOUT", payout, "OTHER", "Voltou a acontecer.").andExpect(status().isCreated());
	}

	@Test
	void driverReportsTheFleetRepasse() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN));
		Account fleet = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER));
		Account driver = member(fleet, Set.of(UserRole.FLEET_DRIVER));
		UUID campaign = CampaignTestData.campaign(jdbc, agency.organizationId(), "ACTIVE", LocalDate.now().plusDays(20));
		UUID repasse = UUID.randomUUID();
		jdbc.update("INSERT INTO fleet_driver_payment (id, fleet_org_id, driver_user_id, campaign_id, reference_month, amount, paid_at, paid_by) "
				+ "VALUES (?, ?, ?, ?, ?, 50, now(), ?)", repasse, fleet.organizationId(), driver.userId(), campaign,
				Date.valueOf(LocalDate.now().withDayOfMonth(1)), fleet.userId());

		report(fleet, "REPASSE", repasse, "NOT_RECEIVED", null)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.reason").value("Quem paga só abre um problema por recibo recusado."));
		report(driver, "REPASSE", repasse, "NOT_RECEIVED", null)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.issue.me").value("REPORTER"))
				.andExpect(jsonPath("$.issue.payerName").value(fleet.name()))
				.andExpect(jsonPath("$.messages").isEmpty());
		assertThat(jdbc.queryForObject("SELECT link FROM notification WHERE user_id = ?", String.class, fleet.userId()))
				.isEqualTo("/fleet/problems/REPASSE/" + repasse);

		message(fleet, "REPASSE", repasse, "{\"text\":\"Pagámos no dia 5.\"}").andExpect(jsonPath("$.issue.status").value("ANSWERED"));
		mvc.perform(post(ISSUES + "/REPASSE/{id}/resolve", repasse).header(HttpHeaders.AUTHORIZATION, bearer(driver.subject())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.issue.status").value("RESOLVED"))
				.andExpect(jsonPath("$.messages[1].event").value("RESOLVED"));
	}

	@Test
	void viaMediaAsAPartyCannotBeAskedForHelp() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN));
		UUID campaign = CampaignTestData.campaign(jdbc, agency.organizationId(), "ACTIVE", LocalDate.now().plusDays(20));
		UUID receivable = UUID.randomUUID();
		jdbc.update("INSERT INTO receivable (id, campaign_id, leg, installment, from_org_id, amount, due_on, status, declared_paid_at) "
				+ "VALUES (?, ?, 'AGENCY_TO_PLATFORM', 1, ?, 300, current_date, 'PENDING', now())", receivable, campaign, agency.organizationId());
		String finance = person(Set.of(UserRole.PLATFORM_FINANCE), user -> {
		});
		String financeToken = bearer(finance, withSecondFactor());

		mvc.perform(post(ISSUES).header(HttpHeaders.AUTHORIZATION, financeToken).contentType(MediaType.APPLICATION_JSON)
						.content("{\"kind\":\"RECEIVABLE\",\"id\":\"" + receivable + "\",\"reason\":\"NOT_RECEIVED\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.issue.me").value("REPORTER"))
				.andExpect(jsonPath("$.issue.platformIsParty").value(true))
				.andExpect(jsonPath("$.issue.receiverName").value("Via Media"))
				.andExpect(jsonPath("$.issue.title").value("Prestação à Via Media"));
		assertThat(jdbc.queryForObject("SELECT link FROM notification WHERE user_id = ?", String.class, agency.userId()))
				.isEqualTo("/agency/problems/RECEIVABLE/" + receivable);

		mvc.perform(post(ISSUES + "/RECEIVABLE/{id}/escalate", receivable).header(HttpHeaders.AUTHORIZATION, bearer(agency.subject())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Este pagamento já é com a Via Media: escreva na conversa."));
	}

	@Test
	void reportAndMessageErrors() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN));
		Account fleet = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER));
		UUID unpaid = payout(agency, fleet.organizationId(), "APPROVED");
		UUID paid = payout(agency, fleet.organizationId(), "PAID");
		UUID rejected = payout(agency, fleet.organizationId(), "REJECTED");

		report(fleet, "PAYOUT", unpaid, "NOT_RECEIVED", null)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Só se reporta um problema depois de o pagamento ser feito."));
		report(fleet, "PAYOUT", paid, "OTHER", " ")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.note").value("Descreva o problema."));
		report(fleet, "PAYOUT", paid, "RECEIPT_REJECTED", null)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.reason").exists());
		mvc.perform(post(ISSUES).header(HttpHeaders.AUTHORIZATION, bearer(fleet.subject())).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.kind").value("Indique o tipo de pagamento."))
				.andExpect(jsonPath("$.fields.id").value("Indique o pagamento."))
				.andExpect(jsonPath("$.fields.reason").value("Escolha o problema."));

		report(fleet, "PAYOUT", paid, "NOT_RECEIVED", null).andExpect(status().isCreated());
		report(fleet, "PAYOUT", paid, "WRONG_AMOUNT", null)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Já há um problema por resolver neste pagamento: abra a conversa em Problemas."));

		message(fleet, "PAYOUT", paid, "{\"text\":\"  \"}")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.text").value("Escreva a mensagem ou anexe um ficheiro."));
		message(fleet, "PAYOUT", paid, "{\"text\":\"" + "a".repeat(2001) + "\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.text").value("A mensagem pode ter até 2000 caracteres."));

		report(agency, "PAYOUT", rejected, "RECEIPT_REJECTED", "O NIF de quem paga está errado.")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.issue.me").value("PAYER"))
				.andExpect(jsonPath("$.issue.openedBy").value("PAYER"));
		assertThat(jdbc.queryForObject("SELECT link FROM notification WHERE user_id = ? AND link LIKE ?", String.class, fleet.userId(), "%" + rejected))
				.isEqualTo("/fleet/problems/PAYOUT/" + rejected);
	}

	@Test
	void nobodySeesOrChangesAnotherAccountsIssues() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN));
		Account fleet = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER));
		Account fleetDriver = member(fleet, Set.of(UserRole.FLEET_DRIVER));
		Account stranger = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER));
		UUID payout = payout(agency, fleet.organizationId(), "PAID");
		UUID unreported = payout(agency, fleet.organizationId(), "PAID");
		report(fleet, "PAYOUT", payout, "NOT_RECEIVED", null).andExpect(status().isCreated());

		for (Account outsider : new Account[] {stranger, fleetDriver}) {
			mvc.perform(get(ISSUES + "/PAYOUT/{id}", payout).header(HttpHeaders.AUTHORIZATION, bearer(outsider.subject())))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.detail").value("Problema não encontrado."));
			message(outsider, "PAYOUT", payout, "{\"text\":\"Olá\"}").andExpect(status().isNotFound());
			mvc.perform(post(ISSUES + "/PAYOUT/{id}/resolve", payout).header(HttpHeaders.AUTHORIZATION, bearer(outsider.subject())))
					.andExpect(status().isNotFound());
			report(outsider, "PAYOUT", unreported, "NOT_RECEIVED", null)
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.detail").value("Pagamento não encontrado."));
			mvc.perform(get(ISSUES).header(HttpHeaders.AUTHORIZATION, bearer(outsider.subject()))).andExpect(jsonPath("$.totalElements").value(0));
		}
		mvc.perform(get(ISSUES + "/PAYOUT/{id}", unreported).header(HttpHeaders.AUTHORIZATION, bearer(fleet.subject()))).andExpect(status().isNotFound());

		String installer = person(Set.of(UserRole.INSTALLER), user -> {
		});
		mvc.perform(get(ISSUES).header(HttpHeaders.AUTHORIZATION, bearer(installer))).andExpect(status().isForbidden());
		mvc.perform(get(ISSUES)).andExpect(status().isUnauthorized());
	}

	private ResultActions report(Account account, String kind, UUID id, String reason, String note) throws Exception {
		String body = "{\"kind\":\"" + kind + "\",\"id\":\"" + id + "\",\"reason\":\"" + reason + "\""
				+ java.util.Optional.ofNullable(note).map(text -> ",\"note\":\"" + text + "\"").orElse("") + "}";
		return mvc.perform(post(ISSUES).header(HttpHeaders.AUTHORIZATION, bearer(account.subject())).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions message(Account account, String kind, UUID id, String body) throws Exception {
		return mvc.perform(post(ISSUES + "/{kind}/{id}/messages", kind, id).header(HttpHeaders.AUTHORIZATION, bearer(account.subject()))
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private UUID payout(Account agency, UUID beneficiaryOrgId, String status) {
		UUID campaign = CampaignTestData.campaign(jdbc, agency.organizationId(), "ACTIVE", LocalDate.now().plusDays(20));
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO payout_request (id, beneficiary_org_id, campaign_id, installment, period_from, period_to, due_on, amount, vat_rate, vat_amount, "
						+ "status, paid_by, payer_org_id, paid_at) VALUES (?, ?, ?, 1, current_date - 30, current_date, current_date, 100, 0.23, 23, ?, 'AGENCY', ?, "
						+ "CASE WHEN ? = 'PAID' THEN now() END)",
				id, beneficiaryOrgId, campaign, status, agency.organizationId(), status);
		return id;
	}

	private Account account(OrganizationType type, Set<UserRole> roles) {
		String name = "Conta de teste " + suffix();
		Organization organization = transactions.execute(status -> organizations.saveAndFlush(Organization.register(type, name,
				TaxNumber.of(validTaxNumber("5")), EmailAddress.of("conta." + suffix() + "@exemplo.pt"))));
		return user(organization.getId(), name, roles);
	}

	private Account member(Account account, Set<UserRole> roles) {
		return user(account.organizationId(), account.name(), roles);
	}

	private Account user(UUID organizationId, String organizationName, Set<UserRole> roles) {
		String subject = UUID.randomUUID().toString();
		return transactions.execute(status -> {
			User user = new User(organizationId, "Responsável de teste", EmailAddress.of(subject + "@exemplo.pt"), roles);
			user.linkIdentity(subject);
			users.saveAndFlush(user);
			return new Account(organizationId, organizationName, user.getId(), subject);
		});
	}

	private UUID userId(String subject) {
		return users.findAuthenticatedBySubject(subject).orElseThrow().getId();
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

	private record Account(UUID organizationId, String name, UUID userId, String subject) {
	}

}

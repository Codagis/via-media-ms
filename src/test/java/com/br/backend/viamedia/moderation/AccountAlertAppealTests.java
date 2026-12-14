package com.br.backend.viamedia.moderation;

import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.moderation.entity.AccountAlert;
import com.br.backend.viamedia.moderation.repository.AccountAlertRepository;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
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
import java.util.Set;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes dos alertas e recursos do lado de quem os recebe (T-01.04): a lista só com os avisos da própria pessoa, o
 * recurso (que também regista que a pessoa viu o aviso), um único recurso por alerta em vigor, a validação do texto,
 * o 404 para avisos de outra pessoa e o alerta encerrado quando o recurso é aceite.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 12/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class AccountAlertAppealTests extends SecurityTestSupport {

	private static final String JUSTIFICATION = "Estive internado no hospital e tenho o comprovativo.";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	AccountAlertRepository alerts;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void listsOnlyTheOwnAlertsNewestFirst() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		UUID userId = userOf(subject);
		UUID reviewer = reviewer();
		AccountAlert warning = alerts.saveAndFlush(AccountAlert.warning(userId, "Carro sem vinil.", "Recoloque o vinil.", LocalDate.now().plusDays(7), reviewer));
		AccountAlert block = alerts.saveAndFlush(AccountAlert.block(userId, "Reincidência.", "A conta foi bloqueada.", reviewer));
		UUID someoneElse = userOf(person(Set.of(UserRole.FLEET_MANAGER), user -> {
		}));
		alerts.saveAndFlush(AccountAlert.block(someoneElse, "Outro motivo.", "Outra mensagem.", reviewer));

		mvc.perform(get("/api/v1/me/account-alerts").header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].id").value(block.getId().toString()))
				.andExpect(jsonPath("$[1].id").value(warning.getId().toString()))
				.andExpect(jsonPath("$[1].kind").value("WARNING"))
				.andExpect(jsonPath("$[1].deadline").value(LocalDate.now().plusDays(7).toString()))
				.andExpect(jsonPath("$[1].seenAt").doesNotExist())
				.andExpect(jsonPath("$[1].appeal").doesNotExist());
	}

	@Test
	void appealIsRecordedOnceAndMarksTheAlertAsSeen() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		AccountAlert warning = alerts.saveAndFlush(AccountAlert.warning(userOf(subject), "Carro sem vinil.", "Recoloque o vinil.", LocalDate.now().plusDays(7),
				reviewer()));

		appeal(warning.getId(), bearer(subject), JUSTIFICATION)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.seenAt").isNotEmpty())
				.andExpect(jsonPath("$.active").value(true))
				.andExpect(jsonPath("$.appeal.text").value(JUSTIFICATION))
				.andExpect(jsonPath("$.appeal.status").value("PENDING"))
				.andExpect(jsonPath("$.appeal.at").isNotEmpty())
				.andExpect(jsonPath("$.appeal.answer").doesNotExist());
		appeal(warning.getId(), bearer(subject), JUSTIFICATION)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.detail").value("Já existe um recurso para este alerta."));
	}

	@Test
	void blockedPersonAppealsAndTheAcceptedAppealClosesTheAlert() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> user.block("Pagamentos em atraso."));
		UUID reviewer = reviewer();
		AccountAlert block = alerts.saveAndFlush(AccountAlert.block(userOf(subject), "Pagamentos em atraso.", "A conta foi bloqueada.", reviewer));

		appeal(block.getId(), bearer(subject), JUSTIFICATION)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.appeal.status").value("PENDING"));

		transactions.executeWithoutResult(status -> {
			AccountAlert stored = alerts.findById(block.getId()).orElseThrow();
			stored.decideAppeal(true, "Comprovativo aceite.", reviewer);
			alerts.saveAndFlush(stored);
		});

		mvc.perform(get("/api/v1/me/account-alerts").header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(jsonPath("$[0].active").value(false))
				.andExpect(jsonPath("$[0].closedNote").value("Comprovativo aceite."))
				.andExpect(jsonPath("$[0].appeal.status").value("ACCEPTED"))
				.andExpect(jsonPath("$[0].appeal.answer").value("Comprovativo aceite."));
	}

	@Test
	void closedAlertCannotBeAppealed() throws Exception {
		String subject = person(Set.of(UserRole.INDEPENDENT_DRIVER), user -> {
		});
		AccountAlert warning = AccountAlert.warning(userOf(subject), "Carro sem vinil.", "Recoloque o vinil.", LocalDate.now().plusDays(7), reviewer());
		warning.close("Retirado pela Via Media.");
		alerts.saveAndFlush(warning);

		appeal(warning.getId(), bearer(subject), JUSTIFICATION)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("domain_rule_violation"))
				.andExpect(jsonPath("$.detail").value("O alerta já está encerrado."));
	}

	@Test
	void shortTextIsRefusedWithTheField() throws Exception {
		String subject = person(Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		AccountAlert block = alerts.saveAndFlush(AccountAlert.block(userOf(subject), "Reincidência.", "A conta foi bloqueada.", reviewer()));

		appeal(block.getId(), bearer(subject), "Discordo.")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.text").value("Explique em 20 a 2000 caracteres porque discorda."));
	}

	@Test
	void alertOfSomeoneElseIsNotFoundAndAnonymousIsRefused() throws Exception {
		String owner = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		AccountAlert block = alerts.saveAndFlush(AccountAlert.block(userOf(owner), "Reincidência.", "A conta foi bloqueada.", reviewer()));
		String someoneElse = bearer(person(Set.of(UserRole.FLEET_MANAGER), user -> {
		}));

		appeal(block.getId(), someoneElse, JUSTIFICATION)
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("not_found"));
		appeal(UUID.randomUUID(), someoneElse, JUSTIFICATION)
				.andExpect(status().isNotFound());
		mvc.perform(get("/api/v1/me/account-alerts"))
				.andExpect(status().isUnauthorized());
	}

	private ResultActions appeal(UUID alertId, String token, String text) throws Exception {
		return mvc.perform(post("/api/v1/me/account-alerts/" + alertId + "/appeal").header(HttpHeaders.AUTHORIZATION, token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"text\":\"" + text + "\"}"));
	}

	private UUID reviewer() {
		return userOf(person(Set.of(UserRole.PLATFORM_OPS), user -> {
		}));
	}

	private UUID userOf(String subject) {
		return jdbc.queryForObject("SELECT id FROM \"user\" WHERE external_subject = ?", UUID.class, subject);
	}

}

package com.br.backend.viamedia.notification;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.identity.enums.NotificationTopic;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.notification.service.NotificationService;
import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes da central de notificações (T-01.02): a nova notificação sobe o contador e aparece no topo, a página e o
 * filtro de não lidas, marcar uma (só as próprias: a de outra pessoa responde 404) ou todas como lidas, a conta
 * bloqueada que ainda marca as suas, o segundo fator, as preferências e a fila de push no disparo.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class NotificationCenterTests extends SecurityTestSupport {

	private static final String INBOX = "/api/v1/notifications";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	NotificationService notifications;

	@Test
	void newNotificationRaisesTheCounterAndComesFirst() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		UUID userId = userId(subject);
		String token = bearer(subject);

		mvc.perform(get(INBOX).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.unread").value(0))
				.andExpect(jsonPath("$.content").isEmpty());

		notifications.notify(userId, NotificationTopic.CONFIRMATIONS, "Confirme a instalação", "A instalação é amanhã.", "/fleet/installations");
		UUID newest = notifications.notify(userId, NotificationTopic.PAYMENTS, "Pagamento recebido", "Recebeu 120,00 €.", "/fleet/payments").orElseThrow();

		mvc.perform(get(INBOX).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.unread").value(2))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.content[0].id").value(newest.toString()))
				.andExpect(jsonPath("$.content[0].title").value("Pagamento recebido"))
				.andExpect(jsonPath("$.content[0].body").value("Recebeu 120,00 €."))
				.andExpect(jsonPath("$.content[0].link").value("/fleet/payments"))
				.andExpect(jsonPath("$.content[0].read").value(false))
				.andExpect(jsonPath("$.content[0].at").exists());

		mvc.perform(get(INBOX).param("size", "1").param("page", "1").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.unread").value(2))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].title").value("Confirme a instalação"));
	}

	@Test
	void clickingMarksOnlyThatNotificationAsRead() throws Exception {
		String subject = person(Set.of(UserRole.ADVERTISER_USER), user -> {
		});
		UUID userId = userId(subject);
		String token = bearer(subject);
		UUID first = notifications.notify(userId, NotificationTopic.ALERTS, "Aviso", "Primeiro aviso.", "/advertiser/campaigns").orElseThrow();
		notifications.notify(userId, NotificationTopic.ALERTS, "Aviso", "Segundo aviso.", null);

		mvc.perform(post(INBOX + "/{id}/read", first).header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isNoContent());
		mvc.perform(post(INBOX + "/{id}/read", first).header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isNoContent());

		mvc.perform(get(INBOX).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.unread").value(1))
				.andExpect(jsonPath("$.content[1].id").value(first.toString()))
				.andExpect(jsonPath("$.content[1].read").value(true))
				.andExpect(jsonPath("$.content[0].read").value(false))
				.andExpect(jsonPath("$.content[0].link").doesNotExist());
		mvc.perform(get(INBOX).param("unreadOnly", "true").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].body").value("Segundo aviso."));
	}

	@Test
	void nobodyReadsOrChangesAnotherPersonsNotifications() throws Exception {
		String owner = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		String stranger = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		UUID notification = notifications.notify(userId(owner), NotificationTopic.ALERTS, "Aviso", "Só para o dono.", null).orElseThrow();

		mvc.perform(post(INBOX + "/{id}/read", notification).header(HttpHeaders.AUTHORIZATION, bearer(stranger)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("not_found"))
				.andExpect(jsonPath("$.detail").value("Notificação não encontrada."));
		mvc.perform(post(INBOX + "/read-all").header(HttpHeaders.AUTHORIZATION, bearer(stranger))).andExpect(status().isNoContent());
		mvc.perform(get(INBOX).header(HttpHeaders.AUTHORIZATION, bearer(stranger))).andExpect(jsonPath("$.totalElements").value(0));
		mvc.perform(get(INBOX).header(HttpHeaders.AUTHORIZATION, bearer(owner)))
				.andExpect(jsonPath("$.unread").value(1))
				.andExpect(jsonPath("$.content[0].read").value(false));
		mvc.perform(post(INBOX + "/{id}/read", UUID.randomUUID()).header(HttpHeaders.AUTHORIZATION, bearer(owner))).andExpect(status().isNotFound());
	}

	@Test
	void readAllClearsTheCounter() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_DRIVER), user -> {
		});
		UUID userId = userId(subject);
		String token = bearer(subject);
		notifications.notify(userId, NotificationTopic.ALERTS, "Aviso", "Um.", null);
		notifications.notify(userId, NotificationTopic.PAYMENTS, "Pagamento", "Dois.", null);

		mvc.perform(post(INBOX + "/read-all").header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isNoContent());

		mvc.perform(get(INBOX).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.unread").value(0))
				.andExpect(jsonPath("$.content[0].read").value(true))
				.andExpect(jsonPath("$.content[1].read").value(true));
		assertThat(jdbc.queryForObject("select count(*) from notification where user_id = ? and version = 1", Long.class, userId)).isEqualTo(2);
	}

	@Test
	void blockedAccountStillMarksItsNotificationsAsRead() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> user.block("Pagamentos em atraso."));
		UUID notification = notifications.notify(userId(subject), NotificationTopic.BLOCKS, "Conta bloqueada", "Pagamentos em atraso.", "/fleet/account").orElseThrow();
		String token = bearer(subject);

		mvc.perform(get(INBOX).header(HttpHeaders.AUTHORIZATION, token)).andExpect(jsonPath("$.unread").value(1));
		mvc.perform(post(INBOX + "/{id}/read", notification).header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isNoContent());
		mvc.perform(post(INBOX + "/read-all").header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isNoContent());
	}

	@Test
	void inboxNeedsAuthenticationAndTheSecondFactorWhenRequired() throws Exception {
		mvc.perform(get(INBOX)).andExpect(status().isUnauthorized());
		mvc.perform(post(INBOX + "/read-all")).andExpect(status().isUnauthorized());

		String staff = person(Set.of(UserRole.PLATFORM_OPS), user -> {
		});
		mvc.perform(get(INBOX).header(HttpHeaders.AUTHORIZATION, bearer(staff)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("mfa_required"));
		mvc.perform(get(INBOX).header(HttpHeaders.AUTHORIZATION, bearer(staff, withSecondFactor()))).andExpect(status().isOk());
	}

	@Test
	void invalidPagingIsRefusedOnTheFields() throws Exception {
		String token = bearer(person(Set.of(UserRole.FLEET_DRIVER), user -> {
		}));

		mvc.perform(get(INBOX).param("page", "-1").param("size", "101").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.page").value("A página não pode ser negativa."))
				.andExpect(jsonPath("$.fields.size").value("Peça no máximo 100 notificações por página."));
	}

	@Test
	void dispatchRespectsPreferencesAndQueuesPushForRegisteredDevices() {
		String subject = person(Set.of(UserRole.FLEET_DRIVER), user -> user.changeNotificationPreferences(false, false));
		UUID userId = userId(subject);

		assertThat(notifications.notify(userId, NotificationTopic.NEW_CAMPAIGNS, "Nova campanha", "Há uma campanha para si.", "/driver/offers")).isEmpty();
		UUID withoutDevice = notifications.notify(userId, NotificationTopic.PAYMENTS, "Pagamento", "Recebido.", null).orElseThrow();
		assertThat(pushDeliveries(withoutDevice)).isZero();

		jdbc.update("insert into push_device (id, user_id, platform, token, last_seen_at) values (?, ?, 'ANDROID', ?, now())",
				UUID.randomUUID(), userId, "token-" + UUID.randomUUID());
		UUID withDevice = notifications.notify(userId, NotificationTopic.ALERTS, "Aviso", "Com push.", null).orElseThrow();
		assertThat(pushDeliveries(withDevice)).isEqualTo(1);
	}

	@Test
	void linkMustPointInsideTheApplication() {
		UUID userId = userId(person(Set.of(UserRole.FLEET_DRIVER), user -> {
		}));

		assertThatThrownBy(() -> notifications.notify(userId, NotificationTopic.ALERTS, "Aviso", "Externo.", "https://evil.test"))
				.isInstanceOf(DomainRuleViolationException.class)
				.hasMessage("O link da notificação tem de apontar para um ecrã da aplicação.");
		assertThatThrownBy(() -> notifications.notify(userId, NotificationTopic.ALERTS, "Aviso", "Externo.", "//evil.test"))
				.isInstanceOf(DomainRuleViolationException.class);
		assertThatThrownBy(() -> notifications.notify(userId, NotificationTopic.ALERTS, " ", "Sem título.", null))
				.isInstanceOf(DomainRuleViolationException.class);
	}

	private long pushDeliveries(UUID notificationId) {
		return jdbc.queryForObject("select count(*) from notification_delivery where notification_id = ? and channel = 'PUSH' and status = 'PENDING'",
				Long.class, notificationId);
	}

	private UUID userId(String subject) {
		return users.findAuthenticatedBySubject(subject).orElseThrow().getId();
	}

}

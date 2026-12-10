package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.PhoneNumber;
import com.br.backend.viamedia.identity.dto.ContactChangeRequest;
import com.br.backend.viamedia.identity.dto.NotificationPreferenceDto;
import com.br.backend.viamedia.identity.dto.NotificationPreferencesRequest;
import com.br.backend.viamedia.identity.dto.UserProfileDto;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.NotificationTopic;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * O meu perfil (T-01.01): os dados de contacto (nome e telefone; o nome segue também para o Keycloak), o e-mail
 * confirmado no Keycloak e as preferências de notificação. O NIF e o IBAN não mudam por aqui.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class ProfileService {

	private final UserRepository users;

	private final UserQueryService queries;

	private final KeycloakAdminClient keycloak;

	private final TransactionTemplate transactions;

	public UserProfileDto changeContact(AuthenticatedUser principal, ContactChangeRequest request) {
		PhoneNumber phone = PhoneNumber.of(request.phone());
		String name = request.name().strip();
		keycloak.rename(principal.subject(), name);
		transactions.executeWithoutResult(status -> {
			User user = users.getRequired(principal.id());
			user.changeContact(name, phone);
			users.saveAndFlush(user);
		});
		return queries.profile(principal.id());
	}

	@Transactional
	public void adoptConfirmedEmail(UUID userId, String email) {
		User user = users.getRequired(userId);
		user.changeEmail(EmailAddress.of(email));
		users.saveAndFlush(user);
	}

	@Transactional(readOnly = true)
	public List<NotificationPreferenceDto> notificationPreferences(UUID userId) {
		User user = users.getRequired(userId);
		Map<NotificationTopic, Boolean> optional = Map.of(
				NotificationTopic.NEW_CAMPAIGNS, user.isNotifyNewCampaigns(),
				NotificationTopic.MARKETING, user.isNotifyMarketing());
		return Arrays.stream(NotificationTopic.values())
				.map(topic -> NotificationPreferenceDto.of(topic, optional.getOrDefault(topic, true)))
				.toList();
	}

	public List<NotificationPreferenceDto> changeNotificationPreferences(UUID userId, NotificationPreferencesRequest request) {
		transactions.executeWithoutResult(status -> {
			User user = users.getRequired(userId);
			user.changeNotificationPreferences(request.newCampaigns(), request.marketing());
			users.saveAndFlush(user);
		});
		return notificationPreferences(userId);
	}

	@Transactional(readOnly = true)
	public boolean wantsNotification(UUID userId, NotificationTopic topic) {
		return notificationPreferences(userId).stream()
				.filter(preference -> preference.code() == topic)
				.allMatch(NotificationPreferenceDto::enabled);
	}

}

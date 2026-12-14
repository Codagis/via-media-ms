package com.br.backend.viamedia.notification.service;

import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.identity.enums.NotificationTopic;
import com.br.backend.viamedia.identity.service.ProfileService;
import com.br.backend.viamedia.notification.dto.NotificationInboxDto;
import com.br.backend.viamedia.notification.entity.Notification;
import com.br.backend.viamedia.notification.entity.NotificationDelivery;
import com.br.backend.viamedia.notification.enums.NotificationChannel;
import com.br.backend.viamedia.notification.repository.NotificationDeliveryRepository;
import com.br.backend.viamedia.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Central de notificações (T-01.02, US-19.01): a caixa de cada pessoa com o contador de não lidas, marcar uma ou todas
 * como lidas e o ponto de disparo dos avisos (RNF-09), usado pelos outros módulos. O disparo respeita as preferências
 * da pessoa e põe na fila a entrega push quando ela tem um dispositivo registado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

	private final NotificationRepository notifications;

	private final NotificationDeliveryRepository deliveries;

	private final ProfileService profiles;

	@Transactional(readOnly = true)
	public NotificationInboxDto inbox(UUID userId, boolean unreadOnly, Pageable pageable) {
		return NotificationInboxDto.of(notifications.countUnread(userId), notifications.findInbox(userId, unreadOnly, pageable));
	}

	@Transactional
	public void markRead(UUID userId, UUID notificationId) {
		notifications.findByIdAndUserId(notificationId, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Notificação não encontrada."))
				.markRead();
	}

	@Transactional
	public int markAllRead(UUID userId) {
		return notifications.markAllRead(userId);
	}

	@Transactional
	public Optional<UUID> notify(UUID userId, NotificationTopic topic, String title, String body, String link) {
		if (!profiles.wantsNotification(userId, topic)) {
			return Optional.empty();
		}
		Notification notification = notifications.save(new Notification(userId, title, body, link));
		queuePush(notification);
		return Optional.of(notification.getId());
	}

	private void queuePush(Notification notification) {
		if (!notifications.hasPushDevice(notification.getUserId())) {
			return;
		}
		deliveries.save(new NotificationDelivery(notification, NotificationChannel.PUSH));
	}

}

package com.br.backend.viamedia.notification.repository;

import com.br.backend.viamedia.notification.dto.NotificationDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

/**
 * Consultas da caixa de notificações de uma pessoa: a página (mais recentes primeiro, opcionalmente só as não lidas), o
 * contador de não lidas, marcar todas como lidas e se a pessoa tem dispositivos para push.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface NotificationCustomRepository {

	Page<NotificationDto> findInbox(UUID userId, boolean unreadOnly, Pageable pageable);

	long countUnread(UUID userId);

	int markAllRead(UUID userId);

	boolean hasPushDevice(UUID userId);

}

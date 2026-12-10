package com.br.backend.viamedia.notification.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Página da caixa de notificações com o total de não lidas da pessoa (o contador do sino), que não depende da página
 * nem do filtro pedidos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record NotificationInboxDto(long unread, List<NotificationDto> content, int page, int size, long totalElements, int totalPages) {

	public static NotificationInboxDto of(long unread, Page<NotificationDto> page) {
		return new NotificationInboxDto(unread, List.copyOf(page.getContent()), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
	}

}

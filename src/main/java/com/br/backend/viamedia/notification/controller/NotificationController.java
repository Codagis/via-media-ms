package com.br.backend.viamedia.notification.controller;

import com.br.backend.viamedia.notification.dto.NotificationInboxDto;
import com.br.backend.viamedia.notification.service.NotificationService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Caixa de notificações da pessoa autenticada (T-01.02): listar com o contador de não lidas e marcar uma ou todas como
 * lidas. Cada pessoa só vê e altera as suas; a notificação de outra pessoa responde 404. Uma conta bloqueada também
 * pode marcar as suas como lidas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Validated
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

	private static final int MAXIMUM_PAGE_SIZE = 100;

	private final NotificationService notifications;

	@GetMapping
	public NotificationInboxDto inbox(@RequestParam(defaultValue = "false") boolean unreadOnly,
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "A página não pode ser negativa.") int page,
			@RequestParam(defaultValue = "20") @Min(value = 1, message = "Peça pelo menos uma notificação por página.") @Max(value = MAXIMUM_PAGE_SIZE, message = "Peça no máximo 100 notificações por página.") int size,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return notifications.inbox(principal.id(), unreadOnly, PageRequest.of(page, size));
	}

	@PostMapping("/{id}/read")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void markRead(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		notifications.markRead(principal.id(), id);
	}

	@PostMapping("/read-all")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void markAllRead(@AuthenticationPrincipal AuthenticatedUser principal) {
		notifications.markAllRead(principal.id());
	}

}

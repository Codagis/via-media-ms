package com.br.backend.viamedia.moderation.controller;

import com.br.backend.viamedia.moderation.dto.AccountAlertDto;
import com.br.backend.viamedia.moderation.dto.AppealRequest;
import com.br.backend.viamedia.moderation.dto.BlockedAccountDto;
import com.br.backend.viamedia.moderation.service.AccountAlertService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Alertas e bloqueios da pessoa autenticada (T-00.05 e T-01.04): a lista, o registo de que os viu e o recurso. Em {@code /api/v1/me}, por isso respondem também a quem tem a
 * conta bloqueada; a pessoa e a conta vêm sempre da sessão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
public class MyAccountAlertController {

	private final AccountAlertService alerts;

	@GetMapping("/blocked-account")
	public BlockedAccountDto blockedAccount(@AuthenticationPrincipal AuthenticatedUser principal) {
		return alerts.blockedAccount(principal.id(), principal.organizationId());
	}

	@GetMapping("/account-alerts")
	public List<AccountAlertDto> myAlerts(@AuthenticationPrincipal AuthenticatedUser principal) {
		return alerts.myAlerts(principal.id());
	}

	@PostMapping("/account-alerts/{id}/seen")
	public AccountAlertDto markSeen(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		return alerts.markSeen(id, principal.id());
	}

	@PostMapping("/account-alerts/{id}/appeal")
	public AccountAlertDto appeal(@PathVariable UUID id, @Valid @RequestBody AppealRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return alerts.appeal(id, principal.id(), request.text());
	}

}

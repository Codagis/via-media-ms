package com.br.backend.viamedia.organization.controller;

import com.br.backend.viamedia.organization.dto.AccountStatusDto;
import com.br.backend.viamedia.organization.service.AccountStatusService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Página de estado da conta (T-00.05): a validação da conta da pessoa autenticada e o que falta enviar. Fica em
 * {@code /api/v1/me}, por isso também responde a quem tem a conta bloqueada. A conta vem sempre da sessão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@RestController
@RequestMapping("/api/v1/me/account-status")
@RequiredArgsConstructor
public class AccountStatusController {

	private final AccountStatusService accounts;

	@GetMapping
	public AccountStatusDto status(@AuthenticationPrincipal AuthenticatedUser principal) {
		return accounts.status(principal.organizationId());
	}

}

package com.br.backend.viamedia.identity.controller;

import com.br.backend.viamedia.identity.dto.MfaSettingsRequest;
import com.br.backend.viamedia.identity.dto.MfaStatusDto;
import com.br.backend.viamedia.identity.service.MfaService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Definições de segurança da própria conta: estado do segundo fator, ligar ou desligar (com step-up) e
 * terminar todas as sessões abertas noutros dispositivos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@RestController
@RequestMapping("/api/v1/me/security")
@RequiredArgsConstructor
public class AccountSecurityController {

	private final MfaService mfa;

	private final KeycloakAdminClient keycloak;

	@GetMapping("/mfa")
	public MfaStatusDto mfaStatus(@AuthenticationPrincipal AuthenticatedUser principal) {
		return mfa.status(principal);
	}

	@PutMapping("/mfa")
	public MfaStatusDto changeMfa(@AuthenticationPrincipal AuthenticatedUser principal, @Valid @RequestBody MfaSettingsRequest request) {
		return mfa.change(principal, request.enabled());
	}

	@PostMapping("/sessions/revoke")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void revokeSessions(@AuthenticationPrincipal AuthenticatedUser principal) {
		keycloak.logout(principal.subject());
	}

}

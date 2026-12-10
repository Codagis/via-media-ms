package com.br.backend.viamedia.identity.controller;

import com.br.backend.viamedia.identity.dto.AccountActivationRequest;
import com.br.backend.viamedia.identity.dto.AccountInviteDto;
import com.br.backend.viamedia.identity.dto.ActivationDto;
import com.br.backend.viamedia.identity.dto.FleetDriverActivationRequest;
import com.br.backend.viamedia.identity.dto.FleetInvitationDto;
import com.br.backend.viamedia.identity.service.AccountActivationService;
import com.br.backend.viamedia.identity.service.FleetDriverInvitationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Registo por link de convite (T-00.04): o motorista que a frota convidou e a pessoa de uma conta criada pela Via
 * Media (ou de um instalador criado pela agência). Não exige sessão: quem tem o link ainda não tem conta, e o token
 * do link é a prova do convite. No fim, a pessoa recebe por e-mail o link para confirmar o e-mail e definir a senha;
 * depois de entrar, lê os seus dados em {@code /api/v1/me}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class InvitationController {

	private static final String ME = "/api/v1/me";

	private final FleetDriverInvitationService fleetInvitations;

	private final AccountActivationService accountActivations;

	@GetMapping("/invitations/{token}")
	public FleetInvitationDto invitation(@PathVariable String token) {
		return fleetInvitations.open(token);
	}

	@PostMapping("/invitations/{token}/accept")
	public ResponseEntity<ActivationDto> acceptInvitation(@PathVariable String token, @Valid @RequestBody FleetDriverActivationRequest request,
			UriComponentsBuilder uris) {
		return ResponseEntity.created(uris.path(ME).build().toUri()).body(fleetInvitations.accept(token, request));
	}

	@GetMapping("/account-invites/{token}")
	public AccountInviteDto accountInvite(@PathVariable String token) {
		return accountActivations.open(token);
	}

	@PostMapping("/account-invites/{token}/accept")
	public ResponseEntity<ActivationDto> activateAccount(@PathVariable String token, @Valid @RequestBody AccountActivationRequest request,
			UriComponentsBuilder uris) {
		return ResponseEntity.created(uris.path(ME).build().toUri()).body(accountActivations.activate(token, request));
	}

}

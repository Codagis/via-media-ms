package com.br.backend.viamedia.identity.controller;

import com.br.backend.viamedia.identity.dto.CompanyMemberDto;
import com.br.backend.viamedia.identity.dto.CompanyMemberInvitationRequest;
import com.br.backend.viamedia.identity.service.CompanyMemberService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pessoas da minha empresa (T-01.06): lista, convite e desativação, só para o administrador da agência e o gestor da
 * frota. A empresa vem sempre da sessão. Fica em {@code /organizations/current} (e não em {@code /me}) para respeitar
 * a conta bloqueada e o segundo fator.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
@RestController
@RequestMapping("/api/v1/organizations/current/members")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'FLEET_MANAGER')")
public class CompanyMemberController {

	private final CompanyMemberService members;

	@GetMapping
	public List<CompanyMemberDto> members(@AuthenticationPrincipal AuthenticatedUser principal) {
		return members.members(principal);
	}

	@PostMapping
	public ResponseEntity<Map<String, UUID>> invite(@Valid @RequestBody CompanyMemberInvitationRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, UriComponentsBuilder uris) {
		UUID id = members.invite(request, principal);
		return ResponseEntity.created(uris.path("/api/v1/organizations/current/members/{id}").buildAndExpand(id).toUri()).body(Map.of("id", id));
	}

	@PostMapping("/{id}/deactivate")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deactivate(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		members.deactivate(id, principal);
	}

}

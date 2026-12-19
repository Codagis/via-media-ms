package com.br.backend.viamedia.identity.controller;

import com.br.backend.viamedia.identity.dto.AgencyInstallersDto;
import com.br.backend.viamedia.identity.dto.InstallerRegistrationDto;
import com.br.backend.viamedia.identity.dto.InstallerRegistrationRequest;
import com.br.backend.viamedia.identity.service.AgencyInstallerService;
import com.br.backend.viamedia.organization.dto.InstallerLookupDto;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Instaladores da empresa de publicidade (T-02.06): lista, pesquisa pelo NIF, registo (ligação de um instalador que já
 * existe ou convite de um novo) e remoção da ligação. Só para o administrador e o utilizador da agência; a agência vem
 * sempre da sessão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@RestController
@RequestMapping("/api/v1/agency/installers")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
public class AgencyInstallerController {

	private final AgencyInstallerService installers;

	@GetMapping
	public AgencyInstallersDto list(@AuthenticationPrincipal AuthenticatedUser principal) {
		return installers.list(principal);
	}

	@GetMapping("/lookup")
	public InstallerLookupDto lookup(@RequestParam String nif, @AuthenticationPrincipal AuthenticatedUser principal) {
		return installers.lookup(nif, principal);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public InstallerRegistrationDto register(@Valid @RequestBody InstallerRegistrationRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		return installers.register(request, principal);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void unlink(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		installers.unlink(id, principal);
	}

}

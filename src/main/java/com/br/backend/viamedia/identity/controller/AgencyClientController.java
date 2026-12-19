package com.br.backend.viamedia.identity.controller;

import com.br.backend.viamedia.commons.dto.PageResponse;
import com.br.backend.viamedia.identity.dto.AgencyClientRequest;
import com.br.backend.viamedia.identity.service.AgencyClientService;
import com.br.backend.viamedia.organization.dto.AgencyClientDto;
import com.br.backend.viamedia.organization.dto.AgencyClientFilter;
import com.br.backend.viamedia.organization.enums.AccountApproval;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.UUID;

/**
 * Clientes (marcas) da empresa de publicidade (T-02.05): lista com pesquisa, filtro pelo estado da validação e
 * paginação, registo e correção. Só para o administrador e o utilizador da agência; a agência vem sempre da sessão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@Validated
@RestController
@RequestMapping("/api/v1/agency/clients")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
public class AgencyClientController {

	private static final int MAXIMUM_PAGE_SIZE = 100;

	private static final int MAXIMUM_SEARCH_LENGTH = 100;

	private final AgencyClientService clients;

	@GetMapping
	public PageResponse<AgencyClientDto> list(
			@RequestParam(required = false) @Size(max = MAXIMUM_SEARCH_LENGTH, message = "Pesquise com no máximo 100 caracteres.") String q,
			@RequestParam(required = false) AccountApproval approval,
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "A página não pode ser negativa.") int page,
			@RequestParam(defaultValue = "20") @Min(value = 1, message = "Peça pelo menos uma marca por página.") @Max(value = MAXIMUM_PAGE_SIZE, message = "Peça no máximo 100 marcas por página.") int size,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return clients.list(principal, new AgencyClientFilter(q, approval), PageRequest.of(page, size));
	}

	@PostMapping
	public ResponseEntity<AgencyClientDto> register(@Valid @RequestBody AgencyClientRequest request, @AuthenticationPrincipal AuthenticatedUser principal,
			UriComponentsBuilder uris) {
		AgencyClientDto client = clients.register(request, principal);
		return ResponseEntity.created(uris.path("/api/v1/agency/clients/{id}").buildAndExpand(client.getId()).toUri()).body(client);
	}

	@PutMapping("/{id}")
	public AgencyClientDto update(@PathVariable UUID id, @Valid @RequestBody AgencyClientRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		return clients.update(id, request, principal);
	}

}

package com.br.backend.viamedia.identity.controller;

import com.br.backend.viamedia.commons.dto.PageResponse;
import com.br.backend.viamedia.identity.dto.CreateUserRequest;
import com.br.backend.viamedia.identity.dto.StatusChangeRequest;
import com.br.backend.viamedia.identity.dto.UserSearchFilter;
import com.br.backend.viamedia.identity.dto.UserSummaryDto;
import com.br.backend.viamedia.identity.service.UserProvisioningService;
import com.br.backend.viamedia.identity.service.UserQueryService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;
import java.util.UUID;

/**
 * Gestão de pessoas pela equipa da Via Media. Consultar está aberto a administração e operações;
 * criar, suspender, bloquear, reativar e repor o segundo fator é exclusivo da administração. Todas as
 * rotas exigem o segundo fator verificado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class UserAdministrationController {

	private static final int MAXIMUM_PAGE_SIZE = 100;

	private final UserQueryService queries;

	private final UserProvisioningService provisioning;

	@GetMapping
	public PageResponse<UserSummaryDto> search(@Valid UserSearchFilter filter,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(MAXIMUM_PAGE_SIZE) int size) {
		return queries.search(filter, PageRequest.of(page, size));
	}

	@PostMapping
	@PreAuthorize("hasRole('PLATFORM_ADMIN')")
	public ResponseEntity<Map<String, UUID>> create(@Valid @RequestBody CreateUserRequest request, UriComponentsBuilder uris) {
		UUID id = provisioning.create(request);
		return ResponseEntity.created(uris.path("/api/v1/admin/users/{id}").buildAndExpand(id).toUri()).body(Map.of("id", id));
	}

	@PostMapping("/{id}/suspend")
	@PreAuthorize("hasRole('PLATFORM_ADMIN')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void suspend(@PathVariable UUID id, @Valid @RequestBody StatusChangeRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		provisioning.suspend(id, request.reason(), principal);
	}

	@PostMapping("/{id}/block")
	@PreAuthorize("hasRole('PLATFORM_ADMIN')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void block(@PathVariable UUID id, @Valid @RequestBody StatusChangeRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		provisioning.block(id, request.reason(), principal);
	}

	@PostMapping("/{id}/reactivate")
	@PreAuthorize("hasRole('PLATFORM_ADMIN')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void reactivate(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		provisioning.reactivate(id, principal);
	}

	@PostMapping("/{id}/mfa/reset")
	@PreAuthorize("hasRole('PLATFORM_ADMIN')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void resetMfa(@PathVariable UUID id) {
		provisioning.resetMfa(id);
	}

	@PostMapping("/{id}/activation-email")
	@PreAuthorize("hasRole('PLATFORM_ADMIN')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void resendActivation(@PathVariable UUID id) {
		provisioning.resendActivation(id);
	}

}

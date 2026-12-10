package com.br.backend.viamedia.fleet.controller;

import com.br.backend.viamedia.fleet.dto.VehicleModelRequest;
import com.br.backend.viamedia.fleet.dto.VehicleRequestDecision;
import com.br.backend.viamedia.fleet.dto.VehicleRequestDto;
import com.br.backend.viamedia.fleet.enums.VehicleRequestStatus;
import com.br.backend.viamedia.fleet.service.VehicleRequestService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Pedidos de inclusão de um modelo no catálogo. A frota e o motorista independente pedem e veem os pedidos da sua
 * conta; a equipa da Via Media vê todos e decide (rotas {@code /admin}, com segundo fator).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class VehicleRequestController {

	private final VehicleRequestService requests;

	@PostMapping("/vehicle-requests")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('FLEET_MANAGER', 'INDEPENDENT_DRIVER')")
	public VehicleRequestDto request(@Valid @RequestBody VehicleModelRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		return requests.request(principal.organizationId(), principal.id(), request);
	}

	@GetMapping("/vehicle-requests")
	@PreAuthorize("hasAnyRole('FLEET_MANAGER', 'INDEPENDENT_DRIVER')")
	public List<VehicleRequestDto> mine(@AuthenticationPrincipal AuthenticatedUser principal) {
		return requests.ofOrganization(principal.organizationId());
	}

	@GetMapping("/admin/vehicle-requests")
	public List<VehicleRequestDto> all(@RequestParam Optional<VehicleRequestStatus> status) {
		return requests.all(status);
	}

	@PostMapping("/admin/vehicle-requests/{id}/decision")
	public VehicleRequestDto decide(@PathVariable UUID id, @Valid @RequestBody VehicleRequestDecision decision,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return requests.decide(id, decision, principal.id());
	}

}

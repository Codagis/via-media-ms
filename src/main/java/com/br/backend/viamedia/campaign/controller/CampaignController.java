package com.br.backend.viamedia.campaign.controller;

import com.br.backend.viamedia.campaign.dto.CampaignDto;
import com.br.backend.viamedia.campaign.dto.CampaignRequest;
import com.br.backend.viamedia.campaign.service.CampaignService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

/**
 * Formulário da campanha da empresa de publicidade (T-02.02): ver, criar e editar o rascunho e publicá-lo. A conta vem
 * sempre da sessão; a campanha de outra conta responde 404.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@RestController
@RequestMapping("/api/v1/campaigns")
@RequiredArgsConstructor
public class CampaignController {

	private final CampaignService campaigns;

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
	public CampaignDto detail(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		return campaigns.detail(principal, id);
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
	public ResponseEntity<CampaignDto> create(@Valid @RequestBody CampaignRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		CampaignDto created = campaigns.create(principal, request);
		return ResponseEntity.created(URI.create("/api/v1/campaigns/" + created.id())).body(created);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
	public CampaignDto update(@PathVariable UUID id, @Valid @RequestBody CampaignRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		return campaigns.update(principal, id, request);
	}

	@PostMapping("/{id}/publish")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
	public CampaignDto publish(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		return campaigns.publish(principal, id);
	}

}

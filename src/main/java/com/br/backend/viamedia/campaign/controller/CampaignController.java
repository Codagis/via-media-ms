package com.br.backend.viamedia.campaign.controller;

import com.br.backend.viamedia.campaign.dto.CampaignDto;
import com.br.backend.viamedia.campaign.dto.CampaignListFilter;
import com.br.backend.viamedia.campaign.dto.CampaignRequest;
import com.br.backend.viamedia.campaign.dto.CampaignSummaryDto;
import com.br.backend.viamedia.campaign.enums.CampaignStatus;
import com.br.backend.viamedia.campaign.service.CampaignService;
import com.br.backend.viamedia.commons.dto.PageResponse;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.net.URI;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Campanhas da empresa de publicidade: a lista com filtros e paginação (T-02.01) e o formulário (T-02.02) para ver,
 * criar e editar o rascunho e publicá-lo. A conta vem sempre da sessão; a campanha de outra conta responde 404.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Validated
@RestController
@RequestMapping("/api/v1/campaigns")
@RequiredArgsConstructor
public class CampaignController {

	private static final int MAXIMUM_PAGE_SIZE = 100;

	private static final int MAXIMUM_SEARCH_LENGTH = 100;

	private final CampaignService campaigns;

	@GetMapping
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
	public PageResponse<CampaignSummaryDto> list(@RequestParam(required = false) Set<CampaignStatus> status,
			@RequestParam(required = false) UUID advertiserOrgId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(required = false) @Size(max = MAXIMUM_SEARCH_LENGTH, message = "Pesquise com no máximo 100 caracteres.") String q,
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "A página não pode ser negativa.") int page,
			@RequestParam(defaultValue = "20") @Min(value = 1, message = "Peça pelo menos uma campanha por página.") @Max(value = MAXIMUM_PAGE_SIZE, message = "Peça no máximo 100 campanhas por página.") int size,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		CampaignListFilter filter = new CampaignListFilter(Optional.ofNullable(status).orElse(Set.of()), advertiserOrgId, from, to, q);
		return campaigns.list(principal, filter, PageRequest.of(page, size));
	}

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

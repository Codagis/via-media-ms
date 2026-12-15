package com.br.backend.viamedia.campaign.controller;

import com.br.backend.viamedia.campaign.dto.PricingQuoteDto;
import com.br.backend.viamedia.campaign.dto.PricingQuoteRequest;
import com.br.backend.viamedia.campaign.service.PricingService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sugestão de preço da campanha (T-02.02), calculada com as regras em vigor e o plano da conta da sessão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@RestController
@RequestMapping("/api/v1/pricing")
@RequiredArgsConstructor
public class PricingController {

	private final PricingService pricing;

	@PostMapping("/quote")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
	public PricingQuoteDto quote(@Valid @RequestBody PricingQuoteRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		return pricing.quote(principal.organizationId(), request);
	}

}

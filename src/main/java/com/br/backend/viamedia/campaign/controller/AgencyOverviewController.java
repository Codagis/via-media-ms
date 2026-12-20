package com.br.backend.viamedia.campaign.controller;

import com.br.backend.viamedia.campaign.dto.AgencyOverviewDto;
import com.br.backend.viamedia.campaign.service.AgencyOverviewService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Painel geral da empresa de publicidade (T-02.08): os números de todas as suas campanhas e as que precisam de atenção.
 * A empresa vem sempre da sessão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 20/12/2026
 */
@RestController
@RequestMapping("/api/v1/agency/overview")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
public class AgencyOverviewController {

	private final AgencyOverviewService overview;

	@GetMapping
	public AgencyOverviewDto overview(@AuthenticationPrincipal AuthenticatedUser principal) {
		return overview.overview(principal);
	}

}

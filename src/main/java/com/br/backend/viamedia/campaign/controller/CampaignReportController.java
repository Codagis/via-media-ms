package com.br.backend.viamedia.campaign.controller;

import com.br.backend.viamedia.campaign.dto.CampaignReportDto;
import com.br.backend.viamedia.campaign.service.CampaignReportService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Relatório final da campanha (T-02.04) para a empresa de publicidade e para a marca anunciante. A conta vem sempre
 * da sessão; a campanha de outra conta responde 404 e a campanha com carros ainda por concluir responde 422.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@RestController
@RequestMapping("/api/v1/campaigns/{id}/report")
@RequiredArgsConstructor
public class CampaignReportController {

	private final CampaignReportService reports;

	@GetMapping
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER', 'ADVERTISER_USER')")
	public CampaignReportDto report(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		return reports.report(principal, id);
	}

}

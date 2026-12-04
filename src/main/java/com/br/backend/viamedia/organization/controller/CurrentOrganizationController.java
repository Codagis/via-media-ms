package com.br.backend.viamedia.organization.controller;

import com.br.backend.viamedia.organization.dto.OrganizationSummaryDto;
import com.br.backend.viamedia.organization.service.OrganizationQueryService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Conta a que pertence a pessoa autenticada. O identificador vem sempre da sessão e nunca do pedido,
 * pelo que ninguém consegue ler a conta de outra organização por aqui.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@RestController
@RequestMapping("/api/v1/organizations/current")
@RequiredArgsConstructor
public class CurrentOrganizationController {

	private final OrganizationQueryService organizations;

	@GetMapping
	public OrganizationSummaryDto current(@AuthenticationPrincipal AuthenticatedUser principal) {
		return organizations.summary(principal.organizationId());
	}

}

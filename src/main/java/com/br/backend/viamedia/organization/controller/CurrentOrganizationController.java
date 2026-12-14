package com.br.backend.viamedia.organization.controller;

import com.br.backend.viamedia.organization.dto.AccountStatusDto;
import com.br.backend.viamedia.organization.dto.CompanyDataRequest;
import com.br.backend.viamedia.organization.dto.CompanyDto;
import com.br.backend.viamedia.organization.dto.IbanChangeRequest;
import com.br.backend.viamedia.organization.dto.IbanRequestDto;
import com.br.backend.viamedia.organization.dto.OrganizationSummaryDto;
import com.br.backend.viamedia.organization.service.AccountStatusService;
import com.br.backend.viamedia.organization.service.BankAccountService;
import com.br.backend.viamedia.organization.service.CompanyDataService;
import com.br.backend.viamedia.organization.service.OrganizationQueryService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.dto.FileSubmission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Conta a que pertence a pessoa autenticada. O identificador vem sempre da sessão e nunca do pedido,
 * pelo que ninguém consegue ler a conta de outra organização por aqui. O motorista independente envia aqui, depois
 * de entrar, o comprovativo bancário do IBAN indicado no cadastro. O responsável de uma conta recusada pede aqui nova
 * análise, depois de corrigir os dados. A agência, a marca e a frota mantêm aqui os dados da empresa e a frota pede um
 * IBAN novo, com o comprovativo bancário (T-01.05).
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

	private final BankAccountService bankAccounts;

	private final AccountStatusService accounts;

	private final CompanyDataService companies;

	@GetMapping
	public OrganizationSummaryDto current(@AuthenticationPrincipal AuthenticatedUser principal) {
		return organizations.summary(principal.organizationId());
	}

	@GetMapping("/company")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'FLEET_MANAGER', 'ADVERTISER_USER')")
	public CompanyDto company(@AuthenticationPrincipal AuthenticatedUser principal) {
		return companies.company(principal.organizationId());
	}

	@PutMapping("/company")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'FLEET_MANAGER', 'ADVERTISER_USER')")
	public CompanyDto updateCompany(@Valid @RequestBody CompanyDataRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		return companies.update(principal.organizationId(), request);
	}

	@PostMapping("/iban-requests")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('FLEET_MANAGER')")
	public IbanRequestDto requestIbanChange(@Valid @RequestBody IbanChangeRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		return bankAccounts.requestChange(principal.organizationId(), principal.id(), request);
	}

	@PostMapping("/iban-proof")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasRole('INDEPENDENT_DRIVER')")
	public void submitIbanProof(@Valid @RequestBody FileSubmission submission, @AuthenticationPrincipal AuthenticatedUser principal) {
		bankAccounts.submitProof(principal.organizationId(), principal.id(), submission.fileId());
	}

	@PostMapping("/resubmission")
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'FLEET_MANAGER', 'INDEPENDENT_DRIVER', 'ADVERTISER_USER')")
	public AccountStatusDto resubmit(@AuthenticationPrincipal AuthenticatedUser principal) {
		return accounts.resubmit(principal.organizationId(), principal.id());
	}

}

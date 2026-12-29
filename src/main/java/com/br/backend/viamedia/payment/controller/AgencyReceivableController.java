package com.br.backend.viamedia.payment.controller;

import com.br.backend.viamedia.payment.dto.AgencyPaymentsDto;
import com.br.backend.viamedia.payment.dto.BrandPaymentRequest;
import com.br.backend.viamedia.payment.dto.ReceivableDto;
import com.br.backend.viamedia.payment.service.AgencyReceivableService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Pagamentos a receber da marca (T-02.09): a lista dos pagamentos da agência, o valor e a data combinados com a marca e
 * a confirmação de que recebeu. Só o administrador da agência; a agência vem sempre da sessão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@RestController
@RequestMapping("/api/v1/agency")
@RequiredArgsConstructor
@PreAuthorize("hasRole('AGENCY_ADMIN')")
public class AgencyReceivableController {

	private final AgencyReceivableService receivables;

	@GetMapping("/payments")
	public AgencyPaymentsDto payments(@AuthenticationPrincipal AuthenticatedUser principal) {
		return receivables.payments(principal);
	}

	@PutMapping("/receivables/{id}")
	public ReceivableDto agree(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable UUID id,
			@Valid @RequestBody BrandPaymentRequest request) {
		return receivables.agree(principal, id, request);
	}

	@PostMapping("/receivables/{id}/mark-paid")
	public ReceivableDto markPaid(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable UUID id) {
		return receivables.markReceived(principal, id);
	}

}

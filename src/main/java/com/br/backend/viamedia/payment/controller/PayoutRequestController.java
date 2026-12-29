package com.br.backend.viamedia.payment.controller;

import com.br.backend.viamedia.payment.dto.PaymentCampaignDto;
import com.br.backend.viamedia.payment.dto.PayoutEligibilityDto;
import com.br.backend.viamedia.payment.dto.PayoutRequestCreateRequest;
import com.br.backend.viamedia.payment.dto.PayoutRequestDto;
import com.br.backend.viamedia.payment.service.PayoutRequestService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Pagamentos a receber das frotas e dos independentes (T-04.04): os pedidos feitos, as campanhas em que recebem, se
 * podem pedir a próxima prestação e o pedido com o recibo. A conta vem sempre da sessão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@RestController
@RequestMapping("/api/v1/payout-requests")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('FLEET_MANAGER', 'INDEPENDENT_DRIVER')")
public class PayoutRequestController {

	private final PayoutRequestService payouts;

	@GetMapping
	public List<PayoutRequestDto> list(@AuthenticationPrincipal AuthenticatedUser principal) {
		return payouts.list(principal);
	}

	@GetMapping("/eligibility")
	public List<PayoutEligibilityDto> eligibility(@AuthenticationPrincipal AuthenticatedUser principal) {
		return payouts.eligibility(principal);
	}

	@GetMapping("/campaigns")
	public List<PaymentCampaignDto> campaigns(@AuthenticationPrincipal AuthenticatedUser principal) {
		return payouts.campaigns(principal);
	}

	@PostMapping
	public PayoutRequestDto request(@AuthenticationPrincipal AuthenticatedUser principal, @Valid @RequestBody PayoutRequestCreateRequest request) {
		return payouts.request(principal, request);
	}

}

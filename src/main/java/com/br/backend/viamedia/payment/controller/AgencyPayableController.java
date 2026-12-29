package com.br.backend.viamedia.payment.controller;

import com.br.backend.viamedia.payment.dto.AgencyBatchPaidRequest;
import com.br.backend.viamedia.payment.dto.AgencyPaymentDecisionRequest;
import com.br.backend.viamedia.payment.dto.BatchPaidDto;
import com.br.backend.viamedia.payment.dto.PaymentFileDto;
import com.br.backend.viamedia.payment.dto.PayoutRequestDto;
import com.br.backend.viamedia.payment.dto.ProofRequest;
import com.br.backend.viamedia.payment.dto.ReceivableDto;
import com.br.backend.viamedia.payment.service.AgencyDirectPaymentService;
import com.br.backend.viamedia.payment.service.AgencyPayableService;
import com.br.backend.viamedia.plan.dto.PlanChargeDto;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Pagamentos a pagar da agência (T-02.10): baixa das prestações à Via Media e das faturas do plano com o comprovativo e,
 * nas campanhas pagas pela agência, os recibos dos participantes, a decisão sobre cada um, a baixa em lote e o ficheiro
 * SEPA. Só o administrador da agência; a agência vem sempre da sessão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Validated
@RestController
@RequestMapping("/api/v1/agency")
@RequiredArgsConstructor
@PreAuthorize("hasRole('AGENCY_ADMIN')")
public class AgencyPayableController {

	private static final MediaType XML = MediaType.APPLICATION_XML;

	private final AgencyPayableService payables;

	private final AgencyDirectPaymentService directPayments;

	@PostMapping("/platform-payments/{id}/mark-paid")
	public ReceivableDto payPlatform(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable UUID id,
			@Valid @RequestBody ProofRequest request) {
		return payables.payPlatform(principal, id, request);
	}

	@PostMapping("/plan-charges/{id}/mark-paid")
	public PlanChargeDto payPlanCharge(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable UUID id,
			@Valid @RequestBody ProofRequest request) {
		return payables.payPlanCharge(principal, id, request);
	}

	@GetMapping("/receipts")
	public List<PayoutRequestDto> receipts(@AuthenticationPrincipal AuthenticatedUser principal) {
		return directPayments.receipts(principal);
	}

	@PostMapping("/payments/{id}/decision")
	public PayoutRequestDto decide(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable UUID id,
			@Valid @RequestBody AgencyPaymentDecisionRequest request) {
		return directPayments.decide(principal, id, request);
	}

	@PostMapping("/payments/batch-paid")
	public BatchPaidDto batchPaid(@AuthenticationPrincipal AuthenticatedUser principal, @Valid @RequestBody AgencyBatchPaidRequest request) {
		return directPayments.batchPaid(principal, request);
	}

	@GetMapping("/payment-file")
	public ResponseEntity<byte[]> paymentFile(@AuthenticationPrincipal AuthenticatedUser principal,
			@RequestParam @NotEmpty(message = "Escolha pelo menos um pagamento.") @Size(max = 200, message = "Escolha no máximo 200 pagamentos de cada vez.")
			List<UUID> ids) {
		PaymentFileDto file = directPayments.paymentFile(principal, ids);
		ContentDisposition disposition = ContentDisposition.attachment().filename(file.fileName(), StandardCharsets.UTF_8).build();
		return ResponseEntity.ok()
				.contentType(XML)
				.header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
				.body(file.content());
	}

}

package com.br.backend.viamedia.payment.controller;

import com.br.backend.viamedia.commons.dto.PageResponse;
import com.br.backend.viamedia.payment.dto.IssueMessageRequest;
import com.br.backend.viamedia.payment.dto.IssueNoteRequest;
import com.br.backend.viamedia.payment.dto.PaymentIssueDetailDto;
import com.br.backend.viamedia.payment.dto.PaymentIssueDto;
import com.br.backend.viamedia.payment.dto.PaymentIssueFilter;
import com.br.backend.viamedia.payment.dto.ReportPaymentIssueRequest;
import com.br.backend.viamedia.payment.enums.IssueKind;
import com.br.backend.viamedia.payment.service.PaymentIssueService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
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

import java.net.URI;
import java.util.Optional;
import java.util.UUID;

/**
 * Problemas com pagamentos (T-01.03): lista com filtros, abrir um problema, a conversa, pedir ajuda à Via Media e dar
 * por resolvido. Usam as partes do pagamento (agência, marca, frota, independente e o motorista no seu repasse) e o
 * Financeiro e a Administração da Via Media (problemas escalados e pagamentos em que a Via Media é parte). O que não é
 * da conta responde 404.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
@Validated
@RestController
@RequestMapping("/api/v1/payment-issues")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER', 'ADVERTISER_USER', 'FLEET_MANAGER', 'FLEET_DRIVER', 'INDEPENDENT_DRIVER', 'PLATFORM_FINANCE', 'PLATFORM_ADMIN')")
public class PaymentIssueController {

	private static final int MAXIMUM_PAGE_SIZE = 100;

	private final PaymentIssueService issues;

	@GetMapping
	public PageResponse<PaymentIssueDto> list(@RequestParam(required = false) Boolean resolved, @RequestParam(required = false) IssueKind kind,
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "A página não pode ser negativa.") int page,
			@RequestParam(defaultValue = "20") @Min(value = 1, message = "Peça pelo menos um problema por página.") @Max(value = MAXIMUM_PAGE_SIZE, message = "Peça no máximo 100 problemas por página.") int size,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return issues.list(principal, new PaymentIssueFilter(resolved, kind), PageRequest.of(page, size));
	}

	@GetMapping("/{kind}/{id}")
	public PaymentIssueDetailDto detail(@PathVariable IssueKind kind, @PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		return issues.detail(principal, kind, id);
	}

	@PostMapping
	public ResponseEntity<PaymentIssueDetailDto> report(@Valid @RequestBody ReportPaymentIssueRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		PaymentIssueDetailDto issue = issues.report(principal, request);
		URI location = URI.create("/api/v1/payment-issues/" + request.kind().name() + "/" + request.id());
		return ResponseEntity.created(location).body(issue);
	}

	@PostMapping("/{kind}/{id}/messages")
	public PaymentIssueDetailDto sendMessage(@PathVariable IssueKind kind, @PathVariable UUID id, @Valid @RequestBody IssueMessageRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return issues.sendMessage(principal, kind, id, request);
	}

	@PostMapping("/{kind}/{id}/escalate")
	public PaymentIssueDetailDto escalate(@PathVariable IssueKind kind, @PathVariable UUID id, @Valid @RequestBody(required = false) IssueNoteRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return issues.escalate(principal, kind, id, noteOf(request));
	}

	@PostMapping("/{kind}/{id}/resolve")
	public PaymentIssueDetailDto resolve(@PathVariable IssueKind kind, @PathVariable UUID id, @Valid @RequestBody(required = false) IssueNoteRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return issues.resolve(principal, kind, id, noteOf(request));
	}

	private static String noteOf(IssueNoteRequest request) {
		return Optional.ofNullable(request).map(IssueNoteRequest::note).orElse(null);
	}

}

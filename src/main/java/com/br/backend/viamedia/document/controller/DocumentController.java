package com.br.backend.viamedia.document.controller;

import com.br.backend.viamedia.document.dto.DocumentDto;
import com.br.backend.viamedia.document.dto.DocumentSubmissionRequest;
import com.br.backend.viamedia.document.dto.DocumentSummaryDto;
import com.br.backend.viamedia.document.enums.DocumentOwnerType;
import com.br.backend.viamedia.document.service.DocumentQueryService;
import com.br.backend.viamedia.document.service.DocumentSubmissionService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Envio de documentos para validação depois de entrar: o Cartão de Cidadão do motorista independente, o certificado
 * de matrícula dos veículos da conta e a certidão permanente e o documento do gerente da empresa. Lista também os
 * documentos já enviados pela conta, com o estado e o motivo da recusa. A conta vem sempre da sessão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
public class DocumentController {

	private final DocumentSubmissionService documents;

	private final DocumentQueryService queries;

	@GetMapping
	@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'FLEET_MANAGER', 'ADVERTISER_USER', 'INDEPENDENT_DRIVER')")
	public List<DocumentSummaryDto> list(@RequestParam(required = false) DocumentOwnerType ownerType, @RequestParam(required = false) UUID ownerId,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		return queries.ofOrganization(principal.organizationId(), ownerType, ownerId);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('INDEPENDENT_DRIVER', 'FLEET_MANAGER', 'AGENCY_ADMIN', 'ADVERTISER_USER')")
	public DocumentDto submit(@Valid @RequestBody DocumentSubmissionRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		return documents.submit(request, principal);
	}

}

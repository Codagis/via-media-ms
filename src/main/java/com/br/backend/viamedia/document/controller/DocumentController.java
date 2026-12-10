package com.br.backend.viamedia.document.controller;

import com.br.backend.viamedia.document.dto.DocumentDto;
import com.br.backend.viamedia.document.dto.DocumentSubmissionRequest;
import com.br.backend.viamedia.document.service.DocumentSubmissionService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Envio de documentos para validação depois de entrar: o Cartão de Cidadão do motorista independente e o certificado
 * de matrícula dos veículos da conta. A conta vem sempre da sessão.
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

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('INDEPENDENT_DRIVER', 'FLEET_MANAGER')")
	public DocumentDto submit(@Valid @RequestBody DocumentSubmissionRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		return documents.submit(request, principal);
	}

}

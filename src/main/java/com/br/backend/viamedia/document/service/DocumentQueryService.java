package com.br.backend.viamedia.document.service;

import com.br.backend.viamedia.document.dto.DocumentSummaryDto;
import com.br.backend.viamedia.document.enums.DocumentOwnerType;
import com.br.backend.viamedia.document.repository.PlatformDocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Documentos enviados pela conta da pessoa autenticada (T-01.05), do mais recente para o mais antigo, com o estado e
 * o motivo da recusa. Só a própria conta os vê: a de outra conta nunca entra no resultado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DocumentQueryService {

	private final PlatformDocumentRepository documents;

	public List<DocumentSummaryDto> ofOrganization(UUID organizationId, DocumentOwnerType ownerType, UUID ownerId) {
		return documents.findByOrganization(organizationId, ownerType, ownerId);
	}

}

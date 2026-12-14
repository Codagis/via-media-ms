package com.br.backend.viamedia.document.repository;

import com.br.backend.viamedia.document.dto.DocumentSummaryDto;
import com.br.backend.viamedia.document.enums.DocumentKind;
import com.br.backend.viamedia.document.enums.DocumentOwnerType;

import java.util.List;
import java.util.UUID;

/**
 * Consultas de leitura dos documentos enviados pelas contas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
public interface PlatformDocumentCustomRepository {

	List<DocumentSummaryDto> findByOrganization(UUID organizationId, DocumentOwnerType ownerType, UUID ownerId);

	boolean existsInReview(DocumentOwnerType ownerType, UUID ownerId, DocumentKind kind);

}

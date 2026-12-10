package com.br.backend.viamedia.document.dto;

import com.br.backend.viamedia.document.enums.DocumentKind;
import com.br.backend.viamedia.document.enums.DocumentOwnerType;
import com.br.backend.viamedia.document.enums.DocumentStatus;

import java.util.UUID;

/**
 * Documento enviado: o tipo, a quem pertence (a pessoa ou o veículo) e o estado da validação.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record DocumentDto(UUID id, DocumentKind kind, DocumentOwnerType ownerType, UUID ownerId, DocumentStatus status) {
}

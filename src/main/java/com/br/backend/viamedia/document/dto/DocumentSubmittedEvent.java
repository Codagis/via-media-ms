package com.br.backend.viamedia.document.dto;

import com.br.backend.viamedia.document.enums.DocumentKind;

import java.util.UUID;

/**
 * Evento publicado quando uma conta envia um documento para validação: é o ponto de disparo do aviso à equipa da Via
 * Media que valida os documentos (RNF-09).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record DocumentSubmittedEvent(UUID documentId, UUID organizationId, DocumentKind kind) {
}

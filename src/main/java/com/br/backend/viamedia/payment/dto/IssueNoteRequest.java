package com.br.backend.viamedia.payment.dto;

import jakarta.validation.constraints.Size;

/**
 * Nota opcional ao pedir ajuda à Via Media ou ao dar um problema por resolvido (obrigatória quando é a Via Media a
 * decidir).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
public record IssueNoteRequest(@Size(max = 1900, message = "A nota pode ter até 1900 caracteres.") String note) {
}

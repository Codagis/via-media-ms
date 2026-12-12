package com.br.backend.viamedia.payment.dto;

import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Mensagem numa conversa de problema: o texto (até 2000 caracteres) e, opcionalmente, o id de um ficheiro enviado pela
 * própria pessoa em {@code /api/v1/files/uploads}. Uma mensagem pode ser só o ficheiro.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
public record IssueMessageRequest(
		@Size(max = 2000, message = "A mensagem pode ter até 2000 caracteres.") String text,
		UUID fileId) {
}

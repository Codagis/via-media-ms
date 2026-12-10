package com.br.backend.viamedia.storage.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Um ficheiro já enviado pela própria pessoa (com {@code POST /api/v1/files/uploads}), indicado pelo seu id.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record FileSubmission(@NotNull(message = "Indique o ficheiro enviado.") UUID fileId) {
}

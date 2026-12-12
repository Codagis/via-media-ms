package com.br.backend.viamedia.moderation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Recurso da pessoa a um alerta ou bloqueio: a justificação, entre 20 e 2000 caracteres.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 12/12/2026
 */
public record AppealRequest(
		@NotBlank(message = "Explique em pelo menos 20 caracteres porque discorda.")
		@Size(min = 20, max = 2000, message = "Explique em 20 a 2000 caracteres porque discorda.") String text) {
}

package com.br.backend.viamedia.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Motivo de uma suspensão ou bloqueio decidido pela administração.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public record StatusChangeRequest(@NotBlank @Size(max = 500) String reason) {

}

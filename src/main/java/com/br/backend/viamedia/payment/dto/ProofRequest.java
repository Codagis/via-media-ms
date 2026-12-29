package com.br.backend.viamedia.payment.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Baixa de um pagamento da agência com o comprovativo da transferência, já enviado por {@code POST /api/v1/files/uploads}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public record ProofRequest(@NotNull(message = "Anexe o comprovativo da transferência.") UUID proofFileId) {
}

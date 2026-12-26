package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.payment.enums.AgencyPaymentDecision;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Decisão da agência sobre o recibo de um participante que ela paga (T-02.10): aceitar, pagar (com o comprovativo
 * opcional da transferência) ou recusar com o motivo.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public record AgencyPaymentDecisionRequest(
		@NotNull(message = "Escolha a decisão.") AgencyPaymentDecision decision,
		@Size(max = 1000, message = "O motivo pode ter até 1000 caracteres.") String note,
		UUID proofFileId) {
}

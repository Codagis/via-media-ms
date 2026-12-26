package com.br.backend.viamedia.payment.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * Baixa de vários pagamentos da agência de uma vez (T-02.10): recibos aceites dos participantes que ela paga e
 * prestações à Via Media, com o comprovativo da transferência (obrigatório se houver prestações à Via Media).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public record AgencyBatchPaidRequest(
		@NotEmpty(message = "Escolha pelo menos um pagamento.")
		@Size(max = 200, message = "Escolha no máximo 200 pagamentos de cada vez.")
		List<@NotNull(message = "Escolha pelo menos um pagamento.") UUID> ids,
		UUID proofFileId) {
}

package com.br.backend.viamedia.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Pedido de pagamento da próxima prestação de uma campanha (T-04.04): o recibo verde ou a fatura-recibo já enviado ({@code POST /api/v1/files/uploads}) e o número do documento.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public record PayoutRequestCreateRequest(
		@NotNull(message = "Escolha a campanha.") UUID campaignId,
		@NotNull(message = "Anexe o recibo verde ou a fatura-recibo.") UUID invoiceFileId,
		@NotBlank(message = "Indique o número do recibo.")
		@Size(max = 70, message = "O número do documento pode ter até 70 caracteres.") String invoiceNumber) {
}

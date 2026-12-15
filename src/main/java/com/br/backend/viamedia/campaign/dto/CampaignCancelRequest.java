package com.br.backend.viamedia.campaign.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Pedido para cancelar uma campanha, com o motivo obrigatório.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record CampaignCancelRequest(
		@NotBlank(message = "Indique o motivo do cancelamento.")
		@Size(max = 500, message = "O motivo pode ter no máximo 500 caracteres.")
		String reason) {
}

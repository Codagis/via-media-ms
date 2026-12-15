package com.br.backend.viamedia.campaign.dto;

import java.util.List;

/**
 * Confirmações no painel: as matrículas à espera de resposta (que a empresa pode retirar) e as vagas por preencher.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record ConfirmationSummaryDto(
		List<String> unconfirmed,
		int openSlots) {
}

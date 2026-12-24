package com.br.backend.viamedia.payment.dto;

import java.util.List;

/**
 * Pagamentos da agência (T-02.09): o que recebe das marcas ({@code toReceive}), o que paga à Via Media
 * ({@code toPlatform}), o que paga diretamente aos participantes ({@code direct}, ainda vazio) e as campanhas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public record AgencyPaymentsDto(
		List<ReceivableDto> toReceive,
		List<ReceivableDto> toPlatform,
		List<Object> direct,
		List<PaymentCampaignDto> campaigns) {
}

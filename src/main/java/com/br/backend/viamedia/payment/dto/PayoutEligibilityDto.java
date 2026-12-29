package com.br.backend.viamedia.payment.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Se a frota ou o independente pode pedir a próxima prestação de uma campanha (T-04.04), com os motivos quando não pode, a data a partir da qual pode, o valor estimado sem IVA, o IVA e os carros.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public record PayoutEligibilityDto(
		UUID campaignId,
		String campaignTitle,
		String payerName,
		boolean eligible,
		List<String> reasons,
		LocalDate nextAllowedAt,
		Integer installment,
		int installments,
		BigDecimal estimatedAmount,
		BigDecimal vatAmount,
		List<PayoutLineDto> lines) {
}

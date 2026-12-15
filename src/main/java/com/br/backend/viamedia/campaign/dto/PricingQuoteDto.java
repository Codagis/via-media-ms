package com.br.backend.viamedia.campaign.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Sugestão de preço da campanha: a sugestão por mês, o valor por mês usado, o total por carro, os meses, o
 * valor por categoria, o detalhe dos fatores, o total dos participantes, a gestão da Via Media e o total para a
 * empresa de publicidade. Valores sem IVA.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record PricingQuoteDto(
		BigDecimal suggestedMonthly,
		BigDecimal monthlyAmount,
		BigDecimal amountPerVehicle,
		int months,
		List<CategoryPriceDto> breakdown,
		List<PriceFactorDto> factors,
		BigDecimal participantsTotal,
		BigDecimal platformFee,
		BigDecimal agencyTotal) {
}

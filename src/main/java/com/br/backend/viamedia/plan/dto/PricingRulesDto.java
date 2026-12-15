package com.br.backend.viamedia.plan.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Regras de preço em vigor (T-08.11), lidas do JSON de {@code pricing_rule_set}: base mensal por categoria, fatores
 * da cidade, dos locais de aplicação e do tamanho do vinil, descontos de duração e a percentagem de gestão usada
 * quando a empresa de publicidade não tem plano.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record PricingRulesDto(
		Map<String, BigDecimal> basePerMonth,
		Map<String, BigDecimal> cityFactor,
		Map<String, BigDecimal> applicationFactor,
		Map<String, BigDecimal> sizeFactor,
		List<DurationDiscountDto> durationDiscount,
		BigDecimal platformFeePct) {
}

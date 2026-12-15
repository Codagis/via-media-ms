package com.br.backend.viamedia.plan.dto;

import java.math.BigDecimal;

/**
 * Desconto de duração das regras de preço: a partir de {@code minMonths} meses, a percentagem {@code pct}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record DurationDiscountDto(int minMonths, BigDecimal pct) {
}

package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.organization.enums.OrganizationType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Um titular a pagar diretamente pela agência numa campanha (T-02.10): nome e IBAN (só nas campanhas pagas pela
 * agência), os carros, o valor de cada prestação sem IVA e o IVA, a próxima prestação por pedir e o recibo por tratar.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public record DirectPayLineDto(
		UUID orgId,
		String name,
		OrganizationType type,
		String iban,
		int vehicles,
		BigDecimal amountPerMonth,
		BigDecimal vatAmount,
		LocalDate nextPaymentOn,
		PayoutRequestDto request) {
}

package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.PaymentPlanKind;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Plano de pagamento aos participantes: único, numa data ({@code date}), ou mensal, num dia fixo do mês ({@code
 * day}).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record PaymentPlanRequest(
		@NotNull(message = "Escolha o plano de pagamento.") PaymentPlanKind kind,
		LocalDate date,
		Integer day) {
}

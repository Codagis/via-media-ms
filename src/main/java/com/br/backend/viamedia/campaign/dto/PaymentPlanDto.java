package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.PaymentPlanKind;

import java.time.LocalDate;

/**
 * Plano de pagamento aos participantes: {@code date} no pagamento único, {@code day} no mensal.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record PaymentPlanDto(PaymentPlanKind kind, LocalDate date, Short day) {
}

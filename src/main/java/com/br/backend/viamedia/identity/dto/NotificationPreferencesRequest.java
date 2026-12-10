package com.br.backend.viamedia.identity.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Preferências de notificação que a pessoa pode mudar: os avisos de novas campanhas e os de marketing. Os outros
 * (confirmações, pagamentos, alertas e bloqueios) seguem sempre.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record NotificationPreferencesRequest(
		@NotNull(message = "Indique se quer receber os avisos de novas campanhas.") Boolean newCampaigns,
		@NotNull(message = "Indique se quer receber os avisos de marketing.") Boolean marketing) {
}

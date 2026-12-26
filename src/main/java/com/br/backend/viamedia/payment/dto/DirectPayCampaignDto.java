package com.br.backend.viamedia.payment.dto;

import java.util.List;
import java.util.UUID;

/**
 * Uma campanha paga diretamente pela agência aos participantes (T-02.10, pacote "só plataforma"), com um titular por
 * linha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public record DirectPayCampaignDto(UUID campaignId, String title, List<DirectPayLineDto> lines) {
}

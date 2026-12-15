package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.ZoneScope;

import java.util.List;

/**
 * Zona da campanha com as vagas que lhe cabem e os concelhos excluídos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record CampaignZoneDto(ZoneScope scope, String district, String municipality, int vehicles, List<String> excluded) {
}

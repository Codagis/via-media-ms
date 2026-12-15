package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.CampaignStatus;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/**
 * Filtros da lista de campanhas (T-02.01): os estados (todos quando vazio), a marca, o período que a campanha tem de
 * tocar e o texto a procurar no título ou no nome da marca.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record CampaignListFilter(Set<CampaignStatus> statuses, UUID advertiserOrgId, LocalDate from, LocalDate to, String text) {

	public CampaignListFilter {
		statuses = Set.copyOf(statuses);
	}

}

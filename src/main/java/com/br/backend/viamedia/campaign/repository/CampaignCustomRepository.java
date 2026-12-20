package com.br.backend.viamedia.campaign.repository;

import com.br.backend.viamedia.campaign.dto.AgencyOverviewRowDto;
import com.br.backend.viamedia.campaign.dto.AttentionCampaignDto;
import com.br.backend.viamedia.campaign.dto.CampaignListFilter;
import com.br.backend.viamedia.campaign.dto.CampaignSummaryDto;
import com.br.backend.viamedia.campaign.dto.ContractRowDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura das campanhas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public interface CampaignCustomRepository {

	Optional<ContractRowDto> findLatestContract(UUID campaignId);

	Page<CampaignSummaryDto> findByAgency(UUID agencyOrgId, CampaignListFilter filter, Pageable pageable);

	AgencyOverviewRowDto findAgencyOverview(UUID agencyOrgId);

	List<AttentionCampaignDto> findAttentionCampaigns(UUID agencyOrgId);

}

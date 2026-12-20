package com.br.backend.viamedia.campaign.service;

import com.br.backend.viamedia.campaign.dto.AgencyOverviewDto;
import com.br.backend.viamedia.campaign.dto.AgencyOverviewRowDto;
import com.br.backend.viamedia.campaign.repository.CampaignRepository;
import com.br.backend.viamedia.organization.service.OrganizationQueryService;
import com.br.backend.viamedia.plan.enums.PlanFeature;
import com.br.backend.viamedia.plan.service.PlanQueryService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.UUID;

/**
 * Números de todas as campanhas da empresa de publicidade da sessão (T-02.08). A taxa de no-show compara os carros que
 * faltaram com os que apareceram na instalação (instalados ou recusados por danos); o tempo de preenchimento vai da
 * publicação ao momento em que a campanha ficou preenchida; os km só contam com a função Quilómetros no plano.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 20/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AgencyOverviewService {

	private final CampaignRepository campaigns;

	private final OrganizationQueryService organizations;

	private final PlanQueryService plans;

	public AgencyOverviewDto overview(AuthenticatedUser principal) {
		UUID agencyId = principal.organizationId();
		AgencyOverviewRowDto row = campaigns.findAgencyOverview(agencyId);
		boolean kmTracking = organizations.planId(agencyId).filter(planId -> plans.includes(planId, PlanFeature.KM_TRACKING)).isPresent();
		long kmTotal = 0;
		if (kmTracking) {
			kmTotal = row.getKmTotal().setScale(0, RoundingMode.HALF_UP).longValue();
		}
		return new AgencyOverviewDto(noShowRate(row), avgFillHours(row), row.getActiveVehicles(), kmTotal, kmTracking,
				campaigns.findAttentionCampaigns(agencyId));
	}

	private static double noShowRate(AgencyOverviewRowDto row) {
		long attended = row.getNoShows() + row.getShowedUp();
		if (attended == 0) {
			return 0;
		}
		return Math.round(row.getNoShows() * 1000.0 / attended) / 10.0;
	}

	private static Long avgFillHours(AgencyOverviewRowDto row) {
		if (row.getAvgFillHours() == null) {
			return null;
		}
		return Math.round(row.getAvgFillHours());
	}

}

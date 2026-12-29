package com.br.backend.viamedia.plan.repository;

import com.br.backend.viamedia.plan.dto.PlanChargeDto;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura das faturas do plano, sempre limitadas à agência indicada (exceto a dos lembretes, que corre
 * sem sessão).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
public interface PlanChargeCustomRepository {

	List<PlanChargeDto> findForAgency(UUID agencyOrgId);

	Optional<PlanChargeDto> findForAgency(UUID agencyOrgId, UUID chargeId);

	List<PlanChargeDto> findOpenDueBy(LocalDate limit);

	boolean existsForCampaign(UUID campaignId);

}

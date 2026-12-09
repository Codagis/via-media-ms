package com.br.backend.viamedia.plan.repository;

import com.br.backend.viamedia.plan.dto.PlanFeatureDto;
import com.br.backend.viamedia.plan.dto.ServicePlanDto;

import java.util.List;
import java.util.UUID;

/**
 * Consultas aos planos de serviço, devolvidas como DTOs.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public interface ServicePlanCustomRepository {

	List<ServicePlanDto> findSelectable();

	List<PlanFeatureDto> findFeatures(List<UUID> planIds);

	boolean isSelectable(UUID planId);

}

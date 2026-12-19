package com.br.backend.viamedia.plan.service;

import com.br.backend.viamedia.plan.dto.PlanDto;
import com.br.backend.viamedia.plan.dto.PlanFeatureDto;
import com.br.backend.viamedia.plan.dto.ServicePlanDto;
import com.br.backend.viamedia.plan.enums.PlanFeature;
import com.br.backend.viamedia.plan.repository.ServicePlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Consulta dos planos de serviço que se podem escolher (os não arquivados), com as funções de cada um, e
 * verificação de que um plano escolhido existe e não está arquivado e de que um plano inclui uma função.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PlanQueryService {

	private final ServicePlanRepository plans;

	public List<PlanDto> selectablePlans() {
		List<ServicePlanDto> selectable = plans.findSelectable();
		Map<UUID, List<PlanFeature>> features = plans.findFeatures(selectable.stream().map(ServicePlanDto::getId).toList()).stream()
				.collect(Collectors.groupingBy(PlanFeatureDto::getPlanId, Collectors.mapping(PlanFeatureDto::getFeature, Collectors.toList())));
		return selectable.stream()
				.map(plan -> new PlanDto(plan.getId(), plan.getName(), plan.getDescription(), plan.getPricePerVehicle(),
						features.getOrDefault(plan.getId(), List.of())))
				.toList();
	}

	public boolean isSelectable(UUID planId) {
		return plans.isSelectable(planId);
	}

	public boolean includes(UUID planId, PlanFeature feature) {
		return plans.findById(planId).filter(plan -> plan.includes(feature)).isPresent();
	}

}

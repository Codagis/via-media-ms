package com.br.backend.viamedia.plan.dto;

import com.br.backend.viamedia.plan.enums.PlanFeature;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Plano que uma empresa de publicidade ou marca direta pode escolher: preço por veículo ativo e por mês (euros,
 * sem IVA) e as funções incluídas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public record PlanDto(
		UUID id,
		String name,
		String description,
		BigDecimal pricePerVehicle,
		List<PlanFeature> features) {

	public PlanDto {
		features = List.copyOf(features);
	}

}

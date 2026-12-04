package com.br.backend.viamedia.plan.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado de uma cobrança do plano à empresa de publicidade.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum PlanChargeStatus implements LifecycleEnum<PlanChargeStatus> {

	PENDING("Por pagar", "Cobrança emitida e por pagar."),

	PAID("Paga", "Cobrança paga.");

	private static final Map<PlanChargeStatus, Set<PlanChargeStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(PAID)),
			Map.entry(PAID, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<PlanChargeStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

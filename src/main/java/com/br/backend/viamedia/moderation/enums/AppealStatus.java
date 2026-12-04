package com.br.backend.viamedia.moderation.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado do recurso de uma pessoa a um alerta ou bloqueio.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum AppealStatus implements LifecycleEnum<AppealStatus> {

	PENDING("Por decidir", "O recurso aguarda decisão."),

	ACCEPTED("Aceite", "O recurso foi aceite e o alerta anulado."),

	REJECTED("Recusado", "O recurso foi recusado.");

	private static final Map<AppealStatus, Set<AppealStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(ACCEPTED, REJECTED)),
			Map.entry(ACCEPTED, Set.of()),
			Map.entry(REJECTED, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<AppealStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

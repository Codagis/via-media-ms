package com.br.backend.viamedia.fleet.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado de um pedido de mudança de situação do motorista.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum ChangeRequestStatus implements LifecycleEnum<ChangeRequestStatus> {

	PENDING("Pendente", "O pedido aguarda tratamento."),

	DONE("Tratado", "A mudança foi feita.");

	private static final Map<ChangeRequestStatus, Set<ChangeRequestStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(DONE)),
			Map.entry(DONE, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<ChangeRequestStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

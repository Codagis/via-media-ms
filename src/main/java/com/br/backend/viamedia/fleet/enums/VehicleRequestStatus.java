package com.br.backend.viamedia.fleet.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado de um pedido para incluir uma marca e modelo que não estão na lista.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum VehicleRequestStatus implements LifecycleEnum<VehicleRequestStatus> {

	PENDING("Pendente", "Aguarda decisão da Via Media."),

	ADDED("Incluído", "O modelo foi acrescentado à lista."),

	REJECTED("Recusado", "O modelo não foi aceite.");

	private static final Map<VehicleRequestStatus, Set<VehicleRequestStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(ADDED, REJECTED)),
			Map.entry(ADDED, Set.of()),
			Map.entry(REJECTED, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<VehicleRequestStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

package com.br.backend.viamedia.fleet.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado do veículo na plataforma. Só participa em campanhas depois de os documentos serem aprovados.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum VehicleStatus implements LifecycleEnum<VehicleStatus> {

	PENDING_DOCS("Documentos pendentes", "Aguarda a aprovação dos documentos.", false),

	ACTIVE("Ativo", "Pode participar em campanhas.", true),

	SUSPENDED("Suspenso", "Impedido de participar em campanhas.", false);

	private static final Map<VehicleStatus, Set<VehicleStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING_DOCS, Set.of(ACTIVE, SUSPENDED)),
			Map.entry(ACTIVE, Set.of(SUSPENDED)),
			Map.entry(SUSPENDED, Set.of(ACTIVE)));

	private final String label;

	private final String description;

	private final boolean eligibleForCampaigns;

	@Override
	public Set<VehicleStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

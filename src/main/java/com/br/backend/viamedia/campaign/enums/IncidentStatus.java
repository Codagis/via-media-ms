package com.br.backend.viamedia.campaign.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado de um incidente registado durante a campanha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum IncidentStatus implements LifecycleEnum<IncidentStatus> {

	OPEN("Aberto", "Incidente por tratar."),

	RESOLVED("Resolvido", "Incidente tratado e fechado.");

	private static final Map<IncidentStatus, Set<IncidentStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(OPEN, Set.of(RESOLVED)),
			Map.entry(RESOLVED, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<IncidentStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

package com.br.backend.viamedia.campaign.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado de uma oferta de participação numa campanha: intenção, aceitação dos termos e indicação das matrículas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum OfferStatus implements LifecycleEnum<OfferStatus> {

	PLEDGED("Intenção registada", "A frota ou o independente manifestou interesse."),

	ACCEPTED("Termos aceites", "Os termos da campanha foram aceites."),

	VEHICLES_ASSIGNED("Veículos indicados", "As matrículas que participam foram indicadas."),

	EXPIRED("Expirada", "A oferta não foi concluída a tempo."),

	WITHDRAWN("Retirada", "A oferta foi retirada por quem a fez.");

	private static final Map<OfferStatus, Set<OfferStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PLEDGED, Set.of(ACCEPTED, EXPIRED, WITHDRAWN)),
			Map.entry(ACCEPTED, Set.of(VEHICLES_ASSIGNED, WITHDRAWN)),
			Map.entry(VEHICLES_ASSIGNED, Set.of(WITHDRAWN)),
			Map.entry(EXPIRED, Set.of()),
			Map.entry(WITHDRAWN, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<OfferStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

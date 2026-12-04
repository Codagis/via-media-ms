package com.br.backend.viamedia.fleet.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado do link de registo de motoristas enviado por uma frota.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum FleetInvitationStatus implements LifecycleEnum<FleetInvitationStatus> {

	PENDING("Pendente", "Link enviado e por usar."),

	ACCEPTED("Aceite", "O motorista registou-se pelo link."),

	EXPIRED("Expirado", "O link passou da validade.");

	private static final Map<FleetInvitationStatus, Set<FleetInvitationStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(ACCEPTED, EXPIRED)),
			Map.entry(ACCEPTED, Set.of()),
			Map.entry(EXPIRED, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<FleetInvitationStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

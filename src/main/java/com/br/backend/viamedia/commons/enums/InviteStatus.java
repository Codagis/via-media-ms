package com.br.backend.viamedia.commons.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Resposta a um convite enviado a quem já tem conta: pendente, aceite ou recusado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum InviteStatus implements LifecycleEnum<InviteStatus> {

	PENDING("Pendente", "O convite aguarda resposta."),

	ACCEPTED("Aceite", "O convite foi aceite."),

	DECLINED("Recusado", "O convite foi recusado.");

	private static final Map<InviteStatus, Set<InviteStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(ACCEPTED, DECLINED)),
			Map.entry(ACCEPTED, Set.of()),
			Map.entry(DECLINED, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<InviteStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

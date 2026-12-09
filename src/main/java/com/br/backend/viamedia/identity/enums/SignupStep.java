package com.br.backend.viamedia.identity.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Ponto onde ficou um registo começado na página pública. Um registo começado pode parar num erro (uma ou
 * mais vezes) e terminar; depois de terminado já não muda.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum SignupStep implements LifecycleEnum<SignupStep> {

	STARTED("Iniciado", "A pessoa começou o registo."),

	ERROR("Com erro", "O registo parou num erro."),

	DONE("Concluído", "O registo foi terminado.");

	private static final Map<SignupStep, Set<SignupStep>> TRANSITIONS = Map.ofEntries(
			Map.entry(STARTED, Set.of(ERROR, DONE)),
			Map.entry(ERROR, Set.of(ERROR, DONE)),
			Map.entry(DONE, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<SignupStep> nextStates() {
		return TRANSITIONS.get(this);
	}

}

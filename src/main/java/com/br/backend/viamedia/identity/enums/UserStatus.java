package com.br.backend.viamedia.identity.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Situação da conta de uma pessoa. Suspensa não entra; bloqueada entra só para ver o histórico, os pendentes e recorrer.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum UserStatus implements LifecycleEnum<UserStatus> {

	ACTIVE("Ativa", "Acesso normal.", true, true),

	SUSPENDED("Suspensa", "Sem acesso até ser reativada.", false, false),

	BLOCKED("Bloqueada", "Entra apenas para consultar e recorrer.", true, false);

	private static final Map<UserStatus, Set<UserStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(ACTIVE, Set.of(SUSPENDED, BLOCKED)),
			Map.entry(SUSPENDED, Set.of(ACTIVE, BLOCKED)),
			Map.entry(BLOCKED, Set.of(ACTIVE)));

	private final String label;

	private final String description;

	private final boolean signInAllowed;

	private final boolean operationAllowed;

	@Override
	public Set<UserStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

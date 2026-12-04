package com.br.backend.viamedia.identity.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado do link de ativação de uma conta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum AccountInviteStatus implements LifecycleEnum<AccountInviteStatus> {

	PENDING("Pendente", "Link enviado e por usar."),

	ACCEPTED("Aceite", "A conta foi ativada."),

	EXPIRED("Expirado", "O link passou da validade."),

	CANCELLED("Cancelado", "O convite foi cancelado por quem o enviou.");

	private static final Map<AccountInviteStatus, Set<AccountInviteStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(ACCEPTED, EXPIRED, CANCELLED)),
			Map.entry(ACCEPTED, Set.of()),
			Map.entry(EXPIRED, Set.of()),
			Map.entry(CANCELLED, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<AccountInviteStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

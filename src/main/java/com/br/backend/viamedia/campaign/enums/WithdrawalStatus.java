package com.br.backend.viamedia.campaign.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Decisão da Via Media sobre um pedido de desistência de uma campanha. A suspensão existe apenas em registos antigos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum WithdrawalStatus implements LifecycleEnum<WithdrawalStatus> {

	PENDING("Por decidir", "O pedido aguarda a análise da Via Media.", false),

	ACCEPTED("Aceite", "Desistência aceite sem penalização.", false),

	WARNED("Aceite com aviso", "Desistência aceite com um aviso à conta.", false),

	SUSPENDED("Suspensa", "Conta suspensa. Apenas em registos antigos.", true),

	BLOCKED("Bloqueada", "A desistência levou ao bloqueio da conta.", false);

	private static final Map<WithdrawalStatus, Set<WithdrawalStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(ACCEPTED, WARNED, BLOCKED)),
			Map.entry(ACCEPTED, Set.of()),
			Map.entry(WARNED, Set.of()),
			Map.entry(SUSPENDED, Set.of()),
			Map.entry(BLOCKED, Set.of()));

	private final String label;

	private final String description;

	private final boolean legacy;

	@Override
	public Set<WithdrawalStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

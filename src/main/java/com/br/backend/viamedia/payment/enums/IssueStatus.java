package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado da conversa sobre um problema de pagamento: aberto, respondido pela outra parte, escalado para a Via Media e
 * resolvido. Escalar só é possível uma vez e um problema resolvido não volta a abrir.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum IssueStatus implements LifecycleEnum<IssueStatus> {

	OPEN("Aberto", "À espera de resposta da outra parte.", false),

	ANSWERED("Respondido", "A outra parte respondeu.", false),

	ESCALATED("Escalado", "A Via Media está a acompanhar.", false),

	RESOLVED("Resolvido", "Problema encerrado.", true);

	private static final Map<IssueStatus, Set<IssueStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(OPEN, Set.of(ANSWERED, ESCALATED, RESOLVED)),
			Map.entry(ANSWERED, Set.of(ESCALATED, RESOLVED)),
			Map.entry(ESCALATED, Set.of(RESOLVED)),
			Map.entry(RESOLVED, Set.of()));

	private final String label;

	private final String description;

	private final boolean closed;

	@Override
	public Set<IssueStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

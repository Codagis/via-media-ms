package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado de um lote de transferências SEPA.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum BatchStatus implements LifecycleEnum<BatchStatus> {

	GENERATED("Gerado", "Lote criado com as transferências."),

	EXPORTED("Exportado", "XML SEPA gerado e enviado ao banco."),

	PAID("Pago", "O banco executou as transferências.");

	private static final Map<BatchStatus, Set<BatchStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(GENERATED, Set.of(EXPORTED)),
			Map.entry(EXPORTED, Set.of(PAID)),
			Map.entry(PAID, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<BatchStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

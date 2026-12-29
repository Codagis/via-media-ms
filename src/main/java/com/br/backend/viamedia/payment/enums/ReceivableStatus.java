package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado de um valor a receber entre empresas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum ReceivableStatus implements LifecycleEnum<ReceivableStatus> {

	PENDING("Por pagar", "Dentro do prazo."),

	PAID("Pago", "Pagamento confirmado."),

	OVERDUE("Em atraso", "Passou a data de vencimento.");

	private static final Map<ReceivableStatus, Set<ReceivableStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(PAID, OVERDUE)),
			Map.entry(OVERDUE, Set.of(PAID, PENDING)),
			Map.entry(PAID, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<ReceivableStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

package com.br.backend.viamedia.organization.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado de um pedido de alteração de IBAN; só vale depois de conferido o comprovativo bancário.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum IbanRequestStatus implements LifecycleEnum<IbanRequestStatus> {

	PENDING("Por decidir", "Aguarda a conferência do comprovativo."),

	APPROVED("Aprovado", "O novo IBAN passa a ser usado nos pagamentos."),

	REJECTED("Recusado", "O pedido foi recusado, com motivo.");

	private static final Map<IbanRequestStatus, Set<IbanRequestStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(APPROVED, REJECTED)),
			Map.entry(APPROVED, Set.of()),
			Map.entry(REJECTED, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<IbanRequestStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

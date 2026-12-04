package com.br.backend.viamedia.identity.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Validação, pela frota, do IBAN do motorista que usa carro próprio.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum IbanValidationStatus implements LifecycleEnum<IbanValidationStatus> {

	PENDING("Por validar", "A frota ainda não conferiu o IBAN."),

	VALIDATED("Validado", "IBAN conferido pela frota."),

	REJECTED("Recusado", "IBAN recusado, com motivo.");

	private static final Map<IbanValidationStatus, Set<IbanValidationStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(VALIDATED, REJECTED)),
			Map.entry(VALIDATED, Set.of()),
			Map.entry(REJECTED, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<IbanValidationStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

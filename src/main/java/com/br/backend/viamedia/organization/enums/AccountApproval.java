package com.br.backend.viamedia.organization.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Validação de uma conta pela administração da Via Media. A conta só opera depois de aprovada.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum AccountApproval implements LifecycleEnum<AccountApproval> {

	PENDING("Por validar", "Aguarda a validação da Via Media."),

	APPROVED("Aprovada", "Conta validada e operacional."),

	REJECTED("Recusada", "Conta recusada, com motivo; pode voltar a pedir validação.");

	private static final Map<AccountApproval, Set<AccountApproval>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(APPROVED, REJECTED)),
			Map.entry(APPROVED, Set.of()),
			Map.entry(REJECTED, Set.of(PENDING)));

	private final String label;

	private final String description;

	@Override
	public Set<AccountApproval> nextStates() {
		return TRANSITIONS.get(this);
	}

}

package com.br.backend.viamedia.document.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Ciclo de um documento: verificação automática pela API antifraude e, na zona cinzenta, revisão manual.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum DocumentStatus implements LifecycleEnum<DocumentStatus> {

	UPLOADED("Enviado", "Documento recebido e por verificar."),

	VERIFYING("Em verificação", "Em análise automática."),

	MANUAL_REVIEW("Revisão manual", "A verificação automática não foi conclusiva; aguarda revisão humana."),

	APPROVED("Aprovado", "Documento válido."),

	REJECTED("Recusado", "Documento recusado, com motivo.");

	private static final Map<DocumentStatus, Set<DocumentStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(UPLOADED, Set.of(VERIFYING)),
			Map.entry(VERIFYING, Set.of(MANUAL_REVIEW, APPROVED, REJECTED)),
			Map.entry(MANUAL_REVIEW, Set.of(APPROVED, REJECTED)),
			Map.entry(APPROVED, Set.of()),
			Map.entry(REJECTED, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<DocumentStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

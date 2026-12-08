package com.br.backend.viamedia.storage.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado de um ficheiro: pendente desde que se pede o link de envio até a API confirmar o objeto no
 * armazenamento (formato real, tamanho e SHA-256); depois, pronto a usar.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum StoredFileStatus implements LifecycleEnum<StoredFileStatus> {

	PENDING("Pendente", "Link de envio pedido; o ficheiro ainda não foi confirmado no armazenamento."),

	READY("Pronto", "Ficheiro confirmado no armazenamento e pronto a usar.");

	private static final Map<StoredFileStatus, Set<StoredFileStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(READY)),
			Map.entry(READY, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<StoredFileStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

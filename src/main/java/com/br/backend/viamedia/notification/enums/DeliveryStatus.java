package com.br.backend.viamedia.notification.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado da entrega de uma notificação num canal.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum DeliveryStatus implements LifecycleEnum<DeliveryStatus> {

	PENDING("Por entregar", "Ainda por enviar ou a tentar novamente."),

	SENT("Entregue", "Enviada com sucesso."),

	FAILED("Falhou", "Esgotou as tentativas de envio.");

	private static final Map<DeliveryStatus, Set<DeliveryStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(PENDING, Set.of(SENT, FAILED)),
			Map.entry(SENT, Set.of()),
			Map.entry(FAILED, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<DeliveryStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

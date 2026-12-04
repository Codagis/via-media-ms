package com.br.backend.viamedia.commons.enums;

import com.br.backend.viamedia.commons.validation.DomainGuard;

import java.util.Set;

/**
 * Enumeração de estados com ciclo de vida: cada estado declara para que estados pode passar. As
 * entidades mudam de estado apenas através de {@link #transitionTo(Enum)}, que recusa transições
 * inválidas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public interface LifecycleEnum<E extends Enum<E> & LifecycleEnum<E>> extends DomainEnum {

	Set<E> nextStates();

	default boolean canTransitionTo(E target) {
		return nextStates().contains(target);
	}

	default boolean isTerminal() {
		return nextStates().isEmpty();
	}

	default E transitionTo(E target) {
		DomainGuard.notNull(target, "O estado de destino");
		DomainGuard.require(canTransitionTo(target), "Mudança de estado inválida: de " + getLabel() + " para " + target.getLabel() + ".");
		return target;
	}

}

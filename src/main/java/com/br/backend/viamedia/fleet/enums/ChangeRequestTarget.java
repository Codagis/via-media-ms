package com.br.backend.viamedia.fleet.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Situação para a qual o motorista pede para mudar.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum ChangeRequestTarget implements DomainEnum {

	INDEPENDENT("Independente", "Passar a trabalhar por conta própria."),

	FLEET("Frota", "Passar a trabalhar para uma frota.");

	private final String label;

	private final String description;

}

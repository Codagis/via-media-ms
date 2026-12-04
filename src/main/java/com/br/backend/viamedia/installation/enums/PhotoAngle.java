package com.br.backend.viamedia.installation.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Ângulo da viatura numa fotografia de instalação, remoção ou dano.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum PhotoAngle implements DomainEnum {

	FRONT("Frente", "Vista da frente."),

	REAR("Traseira", "Vista de trás."),

	LEFT_SIDE("Lateral esquerda", "Vista do lado esquerdo."),

	RIGHT_SIDE("Lateral direita", "Vista do lado direito."),

	DETAIL("Detalhe", "Pormenor de uma área ou dano.");

	private final String label;

	private final String description;

}

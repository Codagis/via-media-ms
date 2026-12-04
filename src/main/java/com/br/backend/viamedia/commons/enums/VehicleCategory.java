package com.br.backend.viamedia.commons.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Categoria comercial do veículo nas campanhas; define o preço base e a segmentação.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum VehicleCategory implements DomainEnum {

	STANDARD("Standard", "Viaturas ligeiras comuns."),

	GREEN("Green", "Viaturas elétricas ou híbridas."),

	PLUS("Plus", "Viaturas maiores ou com mais lugares."),

	PREMIUM("Premium", "Viaturas de gama alta.");

	private final String label;

	private final String description;

}

package com.br.backend.viamedia.fleet.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import com.br.backend.viamedia.commons.enums.VehicleCategory;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Categoria da lista de veículos da Uber, tal como lá aparece, e a categoria de campanha correspondente.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum UberCategory implements DomainEnum {

	STANDARD("UberX", "Categoria base da Uber.", VehicleCategory.STANDARD),

	GREEN("Uber Green", "Viaturas elétricas ou híbridas.", VehicleCategory.GREEN),

	PLUS("UberXL", "Viaturas com mais lugares.", VehicleCategory.PLUS),

	COMFORT("Comfort", "Viaturas mais recentes e espaçosas.", VehicleCategory.PREMIUM),

	BLACK("Uber Black", "Viaturas de gama alta.", VehicleCategory.PREMIUM);

	private final String label;

	private final String description;

	private final VehicleCategory campaignCategory;

}

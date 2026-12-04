package com.br.backend.viamedia.campaign.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Área da viatura onde o vinil da campanha é aplicado. A aplicação integral fica apenas para campanhas antigas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum ApplicationType implements DomainEnum {

	FRONT_DOORS("Portas dianteiras", "Vinil nas duas portas da frente.", false),

	REAR_DOORS("Portas traseiras", "Vinil nas duas portas de trás.", false),

	FRONT_FENDERS("Guarda-lamas dianteiros", "Vinil nos guarda-lamas da frente.", false),

	ROOF("Tejadilho", "Vinil no tejadilho da viatura.", false),

	WINDSHIELD("Para-brisas", "Faixa de vinil no topo do para-brisas.", false),

	REAR_WINDOW("Vidro traseiro", "Vinil microperfurado no vidro de trás.", false),

	INTERIOR("Interior", "Material publicitário no interior da viatura.", false),

	FULL_WRAP("Integral", "Viatura inteira revestida. Disponível apenas em campanhas antigas.", true);

	private final String label;

	private final String description;

	private final boolean legacy;

}

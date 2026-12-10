package com.br.backend.viamedia.fleet.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipo de carroçaria de um veículo, na ordem em que aparece na lista do formulário.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum VehicleBodyType implements DomainEnum {

	SEDAN("Sedan", "Carro de três volumes, com bagageira separada."),

	HATCHBACK("Hatchback", "Carro de dois volumes, com porta traseira."),

	STATION_WAGON("Carrinha", "Carro com bagageira alongada."),

	SUV("SUV", "Utilitário desportivo ou crossover."),

	MPV("Monovolume", "Carro de um volume, com mais lugares.");

	private final String label;

	private final String description;

}

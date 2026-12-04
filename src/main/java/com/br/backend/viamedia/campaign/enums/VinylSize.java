package com.br.backend.viamedia.campaign.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tamanho do vinil aplicado na viatura.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum VinylSize implements DomainEnum {

	SMALL("Pequeno", "Vinil de dimensão reduzida."),

	MEDIUM("Médio", "Vinil de dimensão média."),

	LARGE("Grande", "Vinil de grande dimensão.");

	private final String label;

	private final String description;

}

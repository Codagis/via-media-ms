package com.br.backend.viamedia.tracking.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Motivo de rejeição de um ponto GPS pelos filtros antifraude.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum GpsRejectReason implements DomainEnum {

	IMPOSSIBLE_SPEED("Velocidade impossível", "A distância ao ponto anterior exige uma velocidade irreal."),

	LOW_ACCURACY("Baixa precisão", "A precisão do GPS está abaixo do mínimo aceite."),

	MOCK_LOCATION("Localização simulada", "O dispositivo indica localização falsa."),

	OUT_OF_ORDER("Fora de ordem", "O ponto chegou com hora anterior ao último aceite.");

	private final String label;

	private final String description;

}

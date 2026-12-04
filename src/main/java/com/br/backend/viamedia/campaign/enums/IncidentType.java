package com.br.backend.viamedia.campaign.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipo de incidente que afeta um veículo durante a campanha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum IncidentType implements DomainEnum {

	ACCIDENT("Acidente", "A viatura teve um acidente."),

	VINYL_DAMAGE("Dano no vinil", "O vinil ficou danificado ou descolou."),

	VEHICLE_REPLACEMENT("Substituição de viatura", "O participante trocou de viatura durante a campanha."),

	IMMOBILIZATION("Imobilização", "A viatura está parada e não circula."),

	BREAKDOWN("Avaria", "A viatura avariou."),

	OTHER("Outro", "Outra situação, descrita no incidente.");

	private final String label;

	private final String description;

}

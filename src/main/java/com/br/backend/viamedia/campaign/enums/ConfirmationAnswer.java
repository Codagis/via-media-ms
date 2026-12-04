package com.br.backend.viamedia.campaign.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Resposta do participante ao pedido de confirmação antes da instalação e o estado que daí resulta para o veículo.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum ConfirmationAnswer implements DomainEnum {

	ACCEPTED("Aceite", "O participante confirma que leva o veículo à instalação.", CampaignVehicleStatus.CONFIRMED),

	DECLINED("Recusada", "O participante desiste; a vaga é libertada.", CampaignVehicleStatus.RELEASED),

	NO_RESPONSE("Sem resposta", "O prazo terminou sem resposta; a vaga é libertada.", CampaignVehicleStatus.RELEASED);

	private final String label;

	private final String description;

	private final CampaignVehicleStatus vehicleOutcome;

}

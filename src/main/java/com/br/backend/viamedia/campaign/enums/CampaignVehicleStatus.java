package com.br.backend.viamedia.campaign.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Estado de um veículo numa campanha. Os seis primeiros estados ocupam uma vaga; os restantes são saídas ou desvios.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum CampaignVehicleStatus implements LifecycleEnum<CampaignVehicleStatus> {

	RESERVED("Reservado", "Vaga reservada para o veículo.", true),

	AWAITING_CONFIRMATION("A aguardar confirmação", "Pedido de confirmação enviado ao participante.", true),

	CONFIRMED("Confirmado", "O participante confirmou a presença na instalação.", true),

	FINAL_CONFIRMED("Confirmação final", "Presença reconfirmada no lembrete final antes da instalação.", true),

	INSTALLED("Instalado", "Vinil aplicado; aguarda o arranque da campanha.", true),

	ACTIVE("Ativo", "Em circulação com a campanha; acumula quilómetros.", true),

	REMOVED("Removido", "Vinil retirado no fim da campanha.", false),

	COMPLETED("Concluído", "Participação terminada e pronta para pagamento.", false),

	RELEASED("Libertado", "Vaga libertada por recusa, falta de resposta ou desistência.", false),

	NO_SHOW("Faltou", "O veículo não compareceu à instalação.", false),

	REJECTED_DAMAGE("Recusado por danos", "O instalador recusou a aplicação por danos na viatura.", false),

	INCIDENT("Incidente", "Incidente aberto durante a campanha.", false);

	private static final Map<CampaignVehicleStatus, Set<CampaignVehicleStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(RESERVED, Set.of(AWAITING_CONFIRMATION, CONFIRMED, RELEASED)),
			Map.entry(AWAITING_CONFIRMATION, Set.of(CONFIRMED, RELEASED)),
			Map.entry(CONFIRMED, Set.of(FINAL_CONFIRMED, NO_SHOW, RELEASED)),
			Map.entry(FINAL_CONFIRMED, Set.of(INSTALLED, NO_SHOW, REJECTED_DAMAGE, RELEASED)),
			Map.entry(INSTALLED, Set.of(ACTIVE)),
			Map.entry(ACTIVE, Set.of(INCIDENT, REMOVED)),
			Map.entry(INCIDENT, Set.of(ACTIVE, RELEASED)),
			Map.entry(REMOVED, Set.of(COMPLETED)),
			Map.entry(COMPLETED, Set.of()),
			Map.entry(RELEASED, Set.of()),
			Map.entry(NO_SHOW, Set.of()),
			Map.entry(REJECTED_DAMAGE, Set.of()));

	private final String label;

	private final String description;

	private final boolean slotHolding;

	@Override
	public Set<CampaignVehicleStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

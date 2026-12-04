package com.br.backend.viamedia.campaign.enums;

import com.br.backend.viamedia.commons.enums.LifecycleEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * Ciclo de vida de uma campanha, do rascunho à conclusão. Só fica ativa quando o instalador dá baixa em todos os veículos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum CampaignStatus implements LifecycleEnum<CampaignStatus> {

	DRAFT("Rascunho", "Em preparação; visível apenas para a empresa de publicidade."),

	PUBLISHED("Publicada", "Publicada e à espera da abertura das inscrições."),

	OPEN("Inscrições abertas", "Recebe ofertas de frotas e independentes até preencher as vagas."),

	FILLED("Vagas preenchidas", "Todas as vagas estão ocupadas."),

	INSTALLING("Em instalação", "Os instaladores estão a aplicar o vinil nos veículos."),

	ACTIVE("Ativa", "Todos os veículos instalados; a campanha está na rua."),

	REMOVING("Em remoção", "O vinil está a ser retirado dos veículos."),

	COMPLETED("Concluída", "Campanha terminada e veículos libertados."),

	CANCELLED("Cancelada", "Campanha cancelada antes de terminar.");

	private static final Map<CampaignStatus, Set<CampaignStatus>> TRANSITIONS = Map.ofEntries(
			Map.entry(DRAFT, Set.of(PUBLISHED, CANCELLED)),
			Map.entry(PUBLISHED, Set.of(OPEN, FILLED, CANCELLED)),
			Map.entry(OPEN, Set.of(FILLED, INSTALLING, CANCELLED)),
			Map.entry(FILLED, Set.of(OPEN, INSTALLING, CANCELLED)),
			Map.entry(INSTALLING, Set.of(ACTIVE, CANCELLED)),
			Map.entry(ACTIVE, Set.of(REMOVING, COMPLETED)),
			Map.entry(REMOVING, Set.of(COMPLETED)),
			Map.entry(COMPLETED, Set.of()),
			Map.entry(CANCELLED, Set.of()));

	private final String label;

	private final String description;

	@Override
	public Set<CampaignStatus> nextStates() {
		return TRANSITIONS.get(this);
	}

}

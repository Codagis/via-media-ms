package com.br.backend.viamedia.plan.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Função que um plano desbloqueia à empresa de publicidade. Lançar campanhas faz parte de todos os planos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum PlanFeature implements DomainEnum {

	CAMPAIGNS("Campanhas", "Criar e lançar campanhas.", true),

	KM_TRACKING("Quilómetros", "Acompanhar os quilómetros por GPS.", false),

	MUNICIPAL_LICENSES("Licenças municipais", "Relatórios por concelho para licenciamento.", false),

	BATCH_PAYMENTS("Pagamentos em lote", "Gerar lotes de transferências SEPA.", false),

	VIA_MEDIA_PAYMENTS("Pagamentos pela Via Media", "A Via Media paga aos participantes.", false),

	CATEGORIES("Categorias", "Segmentar por categoria de veículo.", false),

	INSTALLERS("Instaladores", "Gerir instaladores próprios.", false),

	NO_SHOW("Faltas", "Tratar faltas à instalação.", false);

	private final String label;

	private final String description;

	private final boolean includedInEveryPlan;

}

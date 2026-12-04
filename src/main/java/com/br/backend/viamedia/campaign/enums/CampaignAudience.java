package com.br.backend.viamedia.campaign.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Público que pode participar numa campanha: todos, só frotas ou só motoristas independentes.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum CampaignAudience implements DomainEnum {

	ALL("Todos", "Frotas e motoristas independentes.", true, true),

	FLEETS("Frotas", "Apenas empresas de frota.", true, false),

	INDEPENDENTS("Independentes", "Apenas motoristas independentes.", false, true);

	private final String label;

	private final String description;

	private final boolean fleetsAllowed;

	private final boolean independentsAllowed;

}

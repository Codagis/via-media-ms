package com.br.backend.viamedia.organization.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Política da empresa de publicidade para áreas de aplicação com dano visível.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum DamagePolicy implements DomainEnum {

	DO_NOT_APPLY("Não aplicar", "O vinil não é aplicado em áreas danificadas."),

	INSTALLER_DECIDES("Decide o instalador", "O instalador avalia caso a caso.");

	private final String label;

	private final String description;

}

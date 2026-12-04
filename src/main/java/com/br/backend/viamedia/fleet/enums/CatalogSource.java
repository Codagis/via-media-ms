package com.br.backend.viamedia.fleet.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Origem de um modelo na lista de veículos aceites.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum CatalogSource implements DomainEnum {

	UBER("Lista da Uber", "Importado da lista oficial de veículos da Uber."),

	MANUAL("Manual", "Acrescentado pela Via Media.");

	private final String label;

	private final String description;

}

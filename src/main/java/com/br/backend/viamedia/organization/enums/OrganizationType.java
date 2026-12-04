package com.br.backend.viamedia.organization.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipo de conta (empresa ou pessoa) na plataforma.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum OrganizationType implements DomainEnum {

	PLATFORM("Via Media", "A própria Via Media."),

	AGENCY("Empresa de publicidade", "Cria e gere campanhas para anunciantes."),

	ADVERTISER("Anunciante", "Marca cliente de uma empresa de publicidade."),

	FLEET("Frota", "Empresa com motoristas e viaturas."),

	INDEPENDENT("Independente", "Motorista por conta própria."),

	INSTALLER_COMPANY("Empresa instaladora", "Empresa que aplica e retira o vinil.");

	private final String label;

	private final String description;

}

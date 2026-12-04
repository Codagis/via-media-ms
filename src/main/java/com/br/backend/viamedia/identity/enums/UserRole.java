package com.br.backend.viamedia.identity.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Nível de acesso de uma pessoa. Os níveis da plataforma pertencem à equipa da Via Media.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum UserRole implements DomainEnum {

	FLEET_MANAGER("Gestor de frota", "Gere a frota, os motoristas e os veículos.", false),

	FLEET_DRIVER("Motorista de frota", "Conduz uma viatura da frota.", false),

	INDEPENDENT_DRIVER("Motorista independente", "Participa por conta própria com a sua viatura.", false),

	INSTALLER("Instalador", "Aplica e retira o vinil e regista as fotografias.", false),

	AGENCY_ADMIN("Administrador da agência", "Gere a empresa de publicidade, a equipa e as campanhas.", false),

	AGENCY_USER("Utilizador da agência", "Trabalha nas campanhas da empresa de publicidade.", false),

	ADVERTISER_USER("Utilizador do anunciante", "Acompanha as campanhas da sua marca.", false),

	PLATFORM_ADMIN("Administrador da plataforma", "Acesso total à administração da Via Media.", true),

	PLATFORM_OPS("Operações", "Equipa de operações da Via Media.", true),

	PLATFORM_FINANCE("Financeiro", "Equipa financeira da Via Media.", true);

	private final String label;

	private final String description;

	private final boolean platformStaff;

}

package com.br.backend.viamedia.identity.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipo de conta criada pela administração (ou de instalador criado pela agência), ativada por link: o tipo da
 * organização criada na ativação, o nível de acesso do responsável (na equipa vêm do próprio convite) e se é uma
 * marca com contrato direto.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum AccountInviteKind implements DomainEnum {

	TEAM("Equipa Via Media", "Membro da equipa interna.", OrganizationType.PLATFORM, null, false),

	AGENCY("Empresa de publicidade", "Administrador de uma empresa de publicidade.", OrganizationType.AGENCY, UserRole.AGENCY_ADMIN, false),

	DIRECT_BRAND("Marca direta", "Marca que contrata diretamente a Via Media.", OrganizationType.AGENCY, UserRole.AGENCY_ADMIN, true),

	FLEET("Frota", "Gestor de uma empresa de frota.", OrganizationType.FLEET, UserRole.FLEET_MANAGER, false),

	INSTALLER("Instalador", "Instalador convidado por uma empresa de publicidade.", OrganizationType.INSTALLER_COMPANY, UserRole.INSTALLER, false);

	private final String label;

	private final String description;

	private final OrganizationType organizationType;

	private final UserRole holderRole;

	private final boolean directBrand;

	public boolean isCompanyAccount() {
		return organizationType != OrganizationType.PLATFORM;
	}

}

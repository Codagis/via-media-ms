package com.br.backend.viamedia.identity.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipo de registo na página pública, acompanhado também no funil do painel de administração. Cada tipo diz que
 * conta cria, com que nível de acesso entra a primeira pessoa, se é uma empresa que se regista sozinha no
 * cadastro de empresa (T-00.02) e se escolhe um plano.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum SignupFunnelType implements DomainEnum {

	FLEET("Frota", "Registo de uma empresa de frota.", OrganizationType.FLEET, UserRole.FLEET_MANAGER, true, false),

	INDEPENDENT("Independente", "Registo de um motorista independente.", OrganizationType.INDEPENDENT, UserRole.INDEPENDENT_DRIVER, false, false),

	AGENCY("Empresa de publicidade", "Registo de uma empresa de publicidade ou de uma marca com contrato direto.", OrganizationType.AGENCY,
			UserRole.AGENCY_ADMIN, true, true);

	private final String label;

	private final String description;

	private final OrganizationType organizationType;

	private final UserRole accountHolderRole;

	private final boolean companySignup;

	private final boolean planChosen;

}

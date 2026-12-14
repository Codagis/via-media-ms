package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

/**
 * Quem consulta ou age num problema de pagamento: a pessoa, a sua conta, se é do Financeiro ou da Administração da Via
 * Media (que acompanha os problemas escalados e os pagamentos em que a Via Media é parte) e se tem um papel que fala
 * pela conta (agência, marca, gestor de frota ou independente). Um motorista de frota só é parte nos seus repasses.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
public record IssueViewer(UUID userId, UUID organizationId, boolean platform, boolean company) {

	public static final Set<UserRole> PLATFORM_ROLES = Set.of(UserRole.PLATFORM_FINANCE, UserRole.PLATFORM_ADMIN);

	public static final Set<UserRole> COMPANY_ROLES = Set.of(UserRole.AGENCY_ADMIN, UserRole.AGENCY_USER, UserRole.ADVERTISER_USER,
			UserRole.FLEET_MANAGER, UserRole.INDEPENDENT_DRIVER);

	public static IssueViewer of(AuthenticatedUser principal) {
		return new IssueViewer(principal.id(), principal.organizationId(), !Collections.disjoint(principal.roles(), PLATFORM_ROLES),
				!Collections.disjoint(principal.roles(), COMPANY_ROLES));
	}

	public static IssueViewer nobody() {
		return new IssueViewer(null, null, false, false);
	}

}

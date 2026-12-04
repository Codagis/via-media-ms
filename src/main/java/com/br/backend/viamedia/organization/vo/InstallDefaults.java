package com.br.backend.viamedia.organization.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.organization.enums.DamagePolicy;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * Padrões de instalação de uma empresa de publicidade, propostos em cada campanha nova: quem remove o
 * vinil, as condições de remoção, os dias para reclamar danos e a política de danos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record InstallDefaults(
		@Column(name = "default_does_removal") Boolean installerRemoves,
		@Column(name = "default_removal_conditions", columnDefinition = "text") String removalConditions,
		@Column(name = "default_claim_days") Short claimDays,
		@Enumerated(EnumType.STRING) @Column(name = "default_damage_policy", length = 20) DamagePolicy damagePolicy) {

	private static final short MAXIMUM_CLAIM_DAYS = 365;

	public InstallDefaults {
		DomainGuard.notNull(installerRemoves, "Quem remove o vinil");
		DomainGuard.notNull(damagePolicy, "A política de danos");
		DomainGuard.require(claimDays == null || claimDays >= 0 && claimDays <= MAXIMUM_CLAIM_DAYS, "Os dias para reclamar são inválidos.");
	}

}

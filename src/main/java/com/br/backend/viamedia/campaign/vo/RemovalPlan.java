package com.br.backend.viamedia.campaign.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.ScheduledPlace;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

/**
 * Plano de remoção do vinil no fim da campanha: marcação (dia, hora e local), se é o instalador que
 * remove, as condições e os dias que o participante tem para reclamar danos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record RemovalPlan(
		@Embedded
		@AttributeOverride(name = "date", column = @Column(name = "removal_date"))
		@AttributeOverride(name = "time", column = @Column(name = "removal_time"))
		@AttributeOverride(name = "location", column = @Column(name = "removal_location", length = 300))
		ScheduledPlace schedule,
		@Column(name = "removal_by_installer") Boolean byInstaller,
		@Column(name = "removal_conditions", columnDefinition = "text") String conditions,
		@Column(name = "claim_days") Short claimDays) {

	public static final RemovalPlan BY_PARTICIPANT = new RemovalPlan(null, false, null, null);

	private static final short MAXIMUM_CLAIM_DAYS = 365;

	public RemovalPlan {
		DomainGuard.notNull(byInstaller, "Quem remove o vinil");
		DomainGuard.require(!byInstaller || schedule != null, "A remoção pelo instalador precisa de marcação.");
		DomainGuard.require(claimDays == null || claimDays >= 0 && claimDays <= MAXIMUM_CLAIM_DAYS, "Os dias para reclamar são inválidos.");
	}

}

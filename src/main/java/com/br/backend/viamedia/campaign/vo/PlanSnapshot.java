package com.br.backend.viamedia.campaign.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.Money;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

/**
 * Fotografia do plano de serviço da empresa de publicidade no momento em que a campanha é publicada.
 * Mudanças posteriores no plano não alteram as campanhas já publicadas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record PlanSnapshot(
		@Column(name = "plan_name", length = 80) String planName,
		@Embedded
		@AttributeOverride(name = "amount", column = @Column(name = "plan_fee_per_vehicle", precision = 10, scale = 2))
		Money feePerVehicle) {

	public PlanSnapshot {
		planName = DomainGuard.maxLength(planName, 80, "O nome do plano");
		DomainGuard.notNull(feePerVehicle, "A taxa por veículo");
	}

}

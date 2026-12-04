package com.br.backend.viamedia.payment.entity;

import com.br.backend.viamedia.commons.entity.BaseEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.LicensePlate;
import com.br.backend.viamedia.commons.vo.Money;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Linha de um recibo: um veículo (pela matrícula) incluído no pagamento e o valor que lhe corresponde.
 * Pertence ao agregado {@link PayoutRequest}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "payout_line",
		uniqueConstraints = @UniqueConstraint(name = "uq_payout_line", columnNames = { "payout_id", "campaign_vehicle_id" }),
		indexes = @Index(name = "ix_payout_line_campaign_vehicle", columnList = "campaign_vehicle_id"))
public class PayoutLine extends BaseEntity {

	@Getter(AccessLevel.NONE)
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "payout_id", nullable = false, updatable = false)
	private PayoutRequest payout;

	@Column(name = "campaign_vehicle_id", nullable = false, updatable = false)
	private UUID campaignVehicleId;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "plate", nullable = false, length = 8))
	private LicensePlate plate;

	@Embedded
	@AttributeOverride(name = "amount", column = @Column(name = "amount", nullable = false, precision = 12, scale = 2))
	private Money amount;

	PayoutLine(PayoutRequest payout, UUID campaignVehicleId, LicensePlate plate, Money amount) {
		this.payout = DomainGuard.notNull(payout, "O recibo");
		this.campaignVehicleId = DomainGuard.notNull(campaignVehicleId, "O veículo da campanha");
		this.plate = DomainGuard.notNull(plate, "A matrícula");
		this.amount = DomainGuard.notNull(amount, "O valor");
	}

}

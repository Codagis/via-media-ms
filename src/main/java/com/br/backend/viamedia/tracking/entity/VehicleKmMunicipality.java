package com.br.backend.viamedia.tracking.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.Distance;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Quilómetros percorridos por um veículo em campanha em cada concelho, usados nos relatórios das
 * licenças municipais de publicidade.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "campaign_vehicle_km_municipality",
		uniqueConstraints = @UniqueConstraint(name = "uq_campaign_vehicle_km_municipality", columnNames = { "campaign_vehicle_id", "municipality" }),
		indexes = @Index(name = "ix_campaign_vehicle_km_municipality", columnList = "municipality"))
public class VehicleKmMunicipality extends AuditableEntity {

	@Column(name = "campaign_vehicle_id", nullable = false, updatable = false)
	private UUID campaignVehicleId;

	@Column(name = "municipality", nullable = false, updatable = false, length = 80)
	private String municipality;

	@Embedded
	@AttributeOverride(name = "kilometers", column = @Column(name = "km", nullable = false, precision = 12, scale = 2))
	private Distance distance = Distance.ZERO;

	public VehicleKmMunicipality(UUID campaignVehicleId, String municipality) {
		this.campaignVehicleId = DomainGuard.notNull(campaignVehicleId, "O veículo da campanha");
		this.municipality = DomainGuard.maxLength(municipality, 80, "O concelho");
	}

	public void accumulate(Distance distance) {
		this.distance = this.distance.plus(DomainGuard.notNull(distance, "A distância"));
	}

}

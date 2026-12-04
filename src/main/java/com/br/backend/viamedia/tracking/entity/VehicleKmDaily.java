package com.br.backend.viamedia.tracking.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.Distance;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Quilometragem diária de um veículo em campanha, agregada a partir dos pontos GPS aceites. Base da
 * verificação da quilometragem mínima e dos relatórios ao anunciante.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "campaign_vehicle_km_daily", uniqueConstraints = @UniqueConstraint(name = "uq_campaign_vehicle_km_daily", columnNames = { "campaign_vehicle_id", "day" }))
public class VehicleKmDaily extends AuditableEntity {

	@Column(name = "campaign_vehicle_id", nullable = false, updatable = false)
	private UUID campaignVehicleId;

	@Column(name = "day", nullable = false, updatable = false)
	private LocalDate day;

	@Embedded
	@AttributeOverride(name = "kilometers", column = @Column(name = "km", nullable = false, precision = 10, scale = 2))
	private Distance distance = Distance.ZERO;

	@Column(name = "points", nullable = false)
	private int points;

	public VehicleKmDaily(UUID campaignVehicleId, LocalDate day) {
		this.campaignVehicleId = DomainGuard.notNull(campaignVehicleId, "O veículo da campanha");
		this.day = DomainGuard.notNull(day, "O dia");
	}

	public void accumulate(Distance distance, int points) {
		this.distance = this.distance.plus(DomainGuard.notNull(distance, "A distância"));
		this.points += DomainGuard.notNegative(points, "Os pontos");
	}

}

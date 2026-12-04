package com.br.backend.viamedia.tracking.entity;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.GeoCoordinate;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Última posição conhecida de um veículo em campanha, para o mapa ao vivo. Uma linha por veículo,
 * atualizada no lugar a cada lote de pontos GPS.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "campaign_vehicle_position")
public class VehiclePosition implements Persistable<UUID> {

	@Id
	@Column(name = "campaign_vehicle_id", nullable = false, updatable = false)
	private UUID campaignVehicleId;

	@Embedded
	@AttributeOverride(name = "latitude", column = @Column(name = "latitude", nullable = false))
	@AttributeOverride(name = "longitude", column = @Column(name = "longitude", nullable = false))
	private GeoCoordinate coordinate;

	@Column(name = "recorded_at", nullable = false)
	private Instant recordedAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Getter(AccessLevel.NONE)
	@Transient
	private boolean newEntity = true;

	public VehiclePosition(UUID campaignVehicleId, GeoCoordinate coordinate, Instant recordedAt) {
		this.campaignVehicleId = DomainGuard.notNull(campaignVehicleId, "O veículo da campanha");
		moveTo(coordinate, recordedAt);
	}

	public void moveTo(GeoCoordinate coordinate, Instant recordedAt) {
		DomainGuard.notNull(recordedAt, "O instante da posição");
		DomainGuard.require(this.recordedAt == null || recordedAt.isAfter(this.recordedAt), "A posição é mais antiga do que a atual.");
		this.coordinate = DomainGuard.notNull(coordinate, "A coordenada");
		this.recordedAt = recordedAt;
	}

	@Override
	public UUID getId() {
		return campaignVehicleId;
	}

	@Override
	public boolean isNew() {
		return newEntity;
	}

	@PrePersist
	@PreUpdate
	private void stampUpdate() {
		this.updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	@PostPersist
	@PostLoad
	private void markAsPersisted() {
		this.newEntity = false;
	}

}

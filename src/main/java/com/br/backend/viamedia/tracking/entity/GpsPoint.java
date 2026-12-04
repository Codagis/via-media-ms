package com.br.backend.viamedia.tracking.entity;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.GeoCoordinate;
import com.br.backend.viamedia.tracking.enums.GpsRejectReason;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Ponto GPS em bruto enviado pelo app de um veículo em campanha. Tabela de grande volume e só de
 * inserção, com chave sequencial e índice BRIN pelo instante; regista se o ponto foi aceite e, se não,
 * porquê.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@Immutable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "gps_point",
		indexes = {
				@Index(name = "brin_gps_point_recorded_at", columnList = "recorded_at"),
				@Index(name = "ix_gps_point_campaign_vehicle", columnList = "campaign_vehicle_id, recorded_at"),
				@Index(name = "ix_gps_point_user", columnList = "user_id, recorded_at")
		})
public class GpsPoint {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false, updatable = false)
	private Long id;

	@Column(name = "campaign_vehicle_id", nullable = false)
	private UUID campaignVehicleId;

	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Column(name = "recorded_at", nullable = false)
	private Instant recordedAt;

	@Column(name = "received_at", nullable = false)
	private Instant receivedAt;

	@Embedded
	@AttributeOverride(name = "latitude", column = @Column(name = "latitude", nullable = false))
	@AttributeOverride(name = "longitude", column = @Column(name = "longitude", nullable = false))
	private GeoCoordinate coordinate;

	@Column(name = "speed_kmh")
	private Float speedKmh;

	@Column(name = "accuracy_m", nullable = false)
	private float accuracyMeters;

	@Column(name = "mock_location", nullable = false)
	private boolean mockLocation;

	@Column(name = "accepted", nullable = false)
	private boolean accepted;

	@Enumerated(EnumType.STRING)
	@Column(name = "reject_reason", length = 20)
	private GpsRejectReason rejectReason;

	private GpsPoint(UUID campaignVehicleId, UUID userId, Instant recordedAt, GeoCoordinate coordinate, float accuracyMeters) {
		this.campaignVehicleId = DomainGuard.notNull(campaignVehicleId, "O veículo da campanha");
		this.userId = DomainGuard.notNull(userId, "O motorista");
		this.recordedAt = DomainGuard.notNull(recordedAt, "O instante do ponto");
		this.coordinate = DomainGuard.notNull(coordinate, "A coordenada");
		DomainGuard.require(accuracyMeters >= 0, "A precisão não pode ser negativa.");
		this.accuracyMeters = accuracyMeters;
	}

	public static GpsPoint accepted(UUID campaignVehicleId, UUID userId, Instant recordedAt, GeoCoordinate coordinate, float accuracyMeters, Float speedKmh) {
		GpsPoint point = new GpsPoint(campaignVehicleId, userId, recordedAt, coordinate, accuracyMeters);
		point.accepted = true;
		point.speedKmh = speedKmh;
		return point;
	}

	public static GpsPoint rejected(UUID campaignVehicleId, UUID userId, Instant recordedAt, GeoCoordinate coordinate, float accuracyMeters, GpsRejectReason reason) {
		GpsPoint point = new GpsPoint(campaignVehicleId, userId, recordedAt, coordinate, accuracyMeters);
		point.rejectReason = DomainGuard.notNull(reason, "O motivo da rejeição");
		point.mockLocation = reason == GpsRejectReason.MOCK_LOCATION;
		return point;
	}

	@PrePersist
	private void stampReception() {
		this.receivedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}

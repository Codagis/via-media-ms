package com.br.backend.viamedia.installation.entity;

import com.br.backend.viamedia.commons.entity.CreatedEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.GeoCoordinate;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import com.br.backend.viamedia.installation.enums.PhotoAngle;
import com.br.backend.viamedia.installation.enums.PhotoKind;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Fotografia tirada no app durante a instalação, a remoção, um dano ou um comprovativo. É imutável:
 * guarda o link do ficheiro na nuvem, o hash, o nonce, a assinatura do dispositivo e a localização,
 * e fica sinalizada para revisão quando há indícios de fraude.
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
		name = "photo",
		indexes = {
				@Index(name = "ix_photo_campaign_vehicle", columnList = "campaign_vehicle_id, kind"),
				@Index(name = "ix_photo_flagged", columnList = "created_at"),
				@Index(name = "ix_photo_device", columnList = "device_id")
		})
public class Photo extends CreatedEntity {

	private static final String[] NO_FLAGS = new String[0];

	@Column(name = "campaign_vehicle_id", nullable = false)
	private UUID campaignVehicleId;

	@Enumerated(EnumType.STRING)
	@Column(name = "kind", nullable = false, length = 15)
	private PhotoKind kind;

	@Enumerated(EnumType.STRING)
	@Column(name = "angle", nullable = false, length = 12)
	private PhotoAngle angle;

	@Embedded
	@AttributeOverride(name = "fileId", column = @Column(name = "file_id", nullable = false))
	@AttributeOverride(name = "url", column = @Column(name = "file_url", nullable = false, length = FileReference.MAXIMUM_URL_LENGTH))
	private FileReference file;

	@Embedded
	@AttributeOverride(name = "value", column = @Column(name = "sha256", nullable = false, length = 64))
	private Sha256Digest sha256;

	@Column(name = "nonce", nullable = false, unique = true, length = 64)
	private String nonce;

	@Column(name = "captured_at", nullable = false)
	private Instant capturedAt;

	@Embedded
	@AttributeOverride(name = "latitude", column = @Column(name = "latitude"))
	@AttributeOverride(name = "longitude", column = @Column(name = "longitude"))
	private GeoCoordinate location;

	@Column(name = "gps_accuracy_m")
	private Float gpsAccuracyMeters;

	@Column(name = "mock_location", nullable = false)
	private boolean mockLocation;

	@Column(name = "signature", nullable = false, columnDefinition = "text")
	private String signature;

	@Column(name = "device_id", nullable = false)
	private UUID deviceId;

	@Column(name = "flagged", nullable = false)
	private boolean flagged;

	@JdbcTypeCode(SqlTypes.ARRAY)
	@Column(name = "flag_reasons", columnDefinition = "text[]")
	private String[] flagReasons;

	@Column(name = "taken_by", nullable = false)
	private UUID takenBy;

	public Photo(UUID campaignVehicleId, PhotoKind kind, PhotoAngle angle, FileReference file, Sha256Digest sha256, CaptureNonce nonce,
			Instant capturedAt, CaptureDevice device, String signature) {
		DomainGuard.require(device.isActive(), "O dispositivo foi revogado.");
		this.campaignVehicleId = DomainGuard.notNull(campaignVehicleId, "O veículo da campanha");
		this.kind = DomainGuard.notNull(kind, "O tipo de fotografia");
		this.angle = DomainGuard.notNull(angle, "O ângulo");
		this.file = DomainGuard.notNull(file, "O ficheiro");
		this.sha256 = DomainGuard.notNull(sha256, "O hash");
		this.nonce = nonce.getNonce();
		this.capturedAt = DomainGuard.notNull(capturedAt, "O instante da captura");
		this.deviceId = device.getId();
		this.takenBy = device.getUserId();
		this.signature = DomainGuard.notBlank(signature, "A assinatura");
		nonce.consume(takenBy);
	}

	public void locate(GeoCoordinate location, Float gpsAccuracyMeters, boolean mockLocation) {
		this.location = location;
		this.gpsAccuracyMeters = gpsAccuracyMeters;
		this.mockLocation = mockLocation;
	}

	public void flag(List<String> reasons) {
		this.flagReasons = Objects.requireNonNullElse(reasons, List.<String>of()).toArray(NO_FLAGS);
		this.flagged = flagReasons.length > 0;
	}

	public List<String> flagReasons() {
		return List.of(Objects.requireNonNullElse(flagReasons, NO_FLAGS));
	}

}

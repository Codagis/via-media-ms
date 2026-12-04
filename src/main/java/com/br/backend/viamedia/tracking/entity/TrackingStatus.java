package com.br.backend.viamedia.tracking.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.GeoCoordinate;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Estado do rastreio GPS de um motorista: o consentimento (RGPD), a última posição conhecida e os
 * contadores de pontos aceites e rejeitados, com os motivos de rejeição em JSON.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "tracking_status")
public class TrackingStatus extends AuditableEntity {

	private static final String NO_REJECTIONS = "{}";

	@Column(name = "user_id", nullable = false, unique = true, updatable = false)
	private UUID userId;

	@Column(name = "consent", nullable = false)
	private boolean consent;

	@Column(name = "consent_given_at")
	private Instant consentGivenAt;

	@Column(name = "consent_revoked_at")
	private Instant consentRevokedAt;

	@Embedded
	@AttributeOverride(name = "latitude", column = @Column(name = "last_latitude"))
	@AttributeOverride(name = "longitude", column = @Column(name = "last_longitude"))
	private GeoCoordinate lastPosition;

	@Column(name = "last_recorded_at")
	private Instant lastRecordedAt;

	@Column(name = "last_batch_at")
	private Instant lastBatchAt;

	@Column(name = "accepted_points", nullable = false)
	private long acceptedPoints;

	@Column(name = "rejected_points", nullable = false)
	private long rejectedPoints;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "rejected_reasons", nullable = false, columnDefinition = "jsonb")
	private String rejectedReasons = NO_REJECTIONS;

	public TrackingStatus(UUID userId) {
		this.userId = DomainGuard.notNull(userId, "O motorista");
	}

	public void grantConsent() {
		this.consent = true;
		this.consentGivenAt = now();
		this.consentRevokedAt = null;
	}

	public void revokeConsent() {
		DomainGuard.require(consent, "O consentimento já está retirado.");
		this.consent = false;
		this.consentRevokedAt = now();
	}

	public void registerBatch(int accepted, int rejected, String rejectedReasons, GeoCoordinate lastPosition, Instant lastRecordedAt) {
		DomainGuard.require(consent, "O motorista não deu consentimento para o rastreio.");
		this.acceptedPoints += DomainGuard.notNegative(accepted, "Os pontos aceites");
		this.rejectedPoints += DomainGuard.notNegative(rejected, "Os pontos rejeitados");
		this.rejectedReasons = DomainGuard.notBlank(rejectedReasons, "Os motivos de rejeição");
		this.lastPosition = lastPosition;
		this.lastRecordedAt = lastRecordedAt;
		this.lastBatchAt = now();
	}

	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}

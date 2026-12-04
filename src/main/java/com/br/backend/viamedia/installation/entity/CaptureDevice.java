package com.br.backend.viamedia.installation.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.enums.DevicePlatform;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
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
 * Dispositivo móvel registado para capturar fotografias: a chave pública (JWK) com que assina cada
 * fotografia, o seu thumbprint e se foi atestado pela plataforma (Play Integrity ou App Attest).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "capture_device", indexes = @Index(name = "ix_capture_device_user", columnList = "user_id"))
public class CaptureDevice extends AuditableEntity {

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Enumerated(EnumType.STRING)
	@Column(name = "platform", nullable = false, updatable = false, length = 10)
	private DevicePlatform platform;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "public_key_jwk", nullable = false, updatable = false, columnDefinition = "jsonb")
	private String publicKeyJwk;

	@Column(name = "key_thumbprint", nullable = false, unique = true, updatable = false, length = 64)
	private String keyThumbprint;

	@Column(name = "attested", nullable = false)
	private boolean attested;

	@Column(name = "revoked_at")
	private Instant revokedAt;

	public CaptureDevice(UUID userId, DevicePlatform platform, String publicKeyJwk, String keyThumbprint) {
		this.userId = DomainGuard.notNull(userId, "A pessoa");
		this.platform = DomainGuard.notNull(platform, "A plataforma");
		this.publicKeyJwk = DomainGuard.notBlank(publicKeyJwk, "A chave pública");
		this.keyThumbprint = DomainGuard.maxLength(keyThumbprint, 64, "O thumbprint da chave");
	}

	public void markAttested() {
		requireActive();
		this.attested = true;
	}

	public void revoke() {
		requireActive();
		this.revokedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	public boolean isActive() {
		return revokedAt == null;
	}

	private void requireActive() {
		DomainGuard.require(isActive(), "O dispositivo foi revogado.");
	}

}

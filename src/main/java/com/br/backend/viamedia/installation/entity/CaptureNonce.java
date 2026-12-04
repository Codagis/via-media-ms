package com.br.backend.viamedia.installation.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Nonce de uso único emitido pelo servidor antes de cada fotografia. Incluído na assinatura da
 * fotografia, impede o reenvio de imagens antigas ou tiradas fora do app.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "capture_nonce", indexes = @Index(name = "ix_capture_nonce_expires", columnList = "expires_at"))
public class CaptureNonce extends AuditableEntity {

	@Column(name = "nonce", nullable = false, unique = true, updatable = false, length = 64)
	private String nonce;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(name = "expires_at", nullable = false, updatable = false)
	private Instant expiresAt;

	@Column(name = "used_at")
	private Instant usedAt;

	public CaptureNonce(String nonce, UUID userId, Instant expiresAt) {
		this.nonce = DomainGuard.maxLength(nonce, 64, "O nonce");
		this.userId = DomainGuard.notNull(userId, "A pessoa");
		this.expiresAt = DomainGuard.notNull(expiresAt, "A validade");
	}

	public void consume(UUID userId) {
		Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
		DomainGuard.require(usedAt == null, "O nonce já foi usado.");
		DomainGuard.require(now.isBefore(expiresAt), "O nonce expirou.");
		DomainGuard.require(this.userId.equals(userId), "O nonce pertence a outra pessoa.");
		this.usedAt = now;
	}

}

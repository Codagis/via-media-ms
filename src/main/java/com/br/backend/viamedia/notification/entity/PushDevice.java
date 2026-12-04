package com.br.backend.viamedia.notification.entity;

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

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Dispositivo registado para notificações push (token FCM ou APNs) de uma pessoa, com a última vez em
 * que foi visto, para limpar tokens abandonados.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "push_device", indexes = @Index(name = "ix_push_device_user", columnList = "user_id"))
public class PushDevice extends AuditableEntity {

	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Enumerated(EnumType.STRING)
	@Column(name = "platform", nullable = false, length = 10)
	private DevicePlatform platform;

	@Column(name = "token", nullable = false, unique = true, updatable = false, length = 512)
	private String token;

	@Column(name = "last_seen_at", nullable = false)
	private Instant lastSeenAt;

	public PushDevice(UUID userId, DevicePlatform platform, String token) {
		this.userId = DomainGuard.notNull(userId, "A pessoa");
		this.platform = DomainGuard.notNull(platform, "A plataforma");
		this.token = DomainGuard.maxLength(token, 512, "O token");
		touch();
	}

	public void touch() {
		this.lastSeenAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	public void reassignTo(UUID userId) {
		this.userId = DomainGuard.notNull(userId, "A pessoa");
		touch();
	}

}

package com.br.backend.viamedia.notification.entity;

import com.br.backend.viamedia.commons.entity.AuditableEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.notification.enums.DeliveryStatus;
import com.br.backend.viamedia.notification.enums.NotificationChannel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Entrega de uma notificação num canal externo (e-mail ou push), funcionando como fila com novas
 * tentativas: guarda o estado, o número de tentativas e o último erro.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "notification_delivery",
		uniqueConstraints = @UniqueConstraint(name = "uq_notification_delivery", columnNames = { "notification_id", "channel" }),
		indexes = @Index(name = "ix_notification_delivery_pending", columnList = "created_at"))
public class NotificationDelivery extends AuditableEntity {

	public static final short MAXIMUM_ATTEMPTS = 5;

	@Column(name = "notification_id", nullable = false, updatable = false)
	private UUID notificationId;

	@Enumerated(EnumType.STRING)
	@Column(name = "channel", nullable = false, updatable = false, length = 10)
	private NotificationChannel channel;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private DeliveryStatus status = DeliveryStatus.PENDING;

	@Column(name = "attempts", nullable = false)
	private short attempts;

	@Column(name = "sent_at")
	private Instant sentAt;

	@Column(name = "last_error", length = 1000)
	private String lastError;

	public NotificationDelivery(Notification notification, NotificationChannel channel) {
		this.notificationId = DomainGuard.notNull(notification, "A notificação").getId();
		this.channel = DomainGuard.notNull(channel, "O canal");
	}

	public void markSent() {
		requirePending();
		this.attempts++;
		this.status = status.transitionTo(DeliveryStatus.SENT);
		this.sentAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
		this.lastError = null;
	}

	public void registerFailure(String error) {
		requirePending();
		this.attempts++;
		this.lastError = DomainGuard.maxLength(error, 1000, "O erro");
		giveUpWhenExhausted();
	}

	private void giveUpWhenExhausted() {
		if (attempts < MAXIMUM_ATTEMPTS) {
			return;
		}
		this.status = status.transitionTo(DeliveryStatus.FAILED);
	}

	private void requirePending() {
		DomainGuard.require(status == DeliveryStatus.PENDING, "A entrega já está concluída.");
	}

}

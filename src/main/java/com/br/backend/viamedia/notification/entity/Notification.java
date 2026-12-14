package com.br.backend.viamedia.notification.entity;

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
 * Notificação na caixa de entrada de uma pessoa no app e no painel, com o link para o ecrã
 * relacionado. As entregas por e-mail e push são registadas em {@link NotificationDelivery}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "notification",
		indexes = {
				@Index(name = "ix_notification_user", columnList = "user_id, created_at DESC"),
				@Index(name = "ix_notification_unread", columnList = "user_id")
		})
public class Notification extends AuditableEntity {

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(name = "title", nullable = false, updatable = false, length = 200)
	private String title;

	@Column(name = "body", nullable = false, updatable = false, length = 2000)
	private String body;

	@Column(name = "link", updatable = false, length = 500)
	private String link;

	@Column(name = "read_at")
	private Instant readAt;

	public Notification(UUID userId, String title, String body, String link) {
		this.userId = DomainGuard.notNull(userId, "O destinatário");
		this.title = DomainGuard.maxLength(title, 200, "O título");
		this.body = DomainGuard.maxLength(body, 2000, "O texto");
		this.link = DomainGuard.optionalMaxLength(link, 500, "O link");
		DomainGuard.require(isInternalLink(this.link), "O link da notificação tem de apontar para um ecrã da aplicação.");
	}

	private static boolean isInternalLink(String link) {
		return link == null || (link.startsWith("/") && !link.startsWith("//"));
	}

	public void markRead() {
		if (isRead()) {
			return;
		}
		this.readAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	public boolean isRead() {
		return readAt != null;
	}

}

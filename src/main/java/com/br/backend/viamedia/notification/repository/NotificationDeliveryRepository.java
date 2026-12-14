package com.br.backend.viamedia.notification.repository;

import com.br.backend.viamedia.notification.entity.NotificationDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório da fila de entregas das notificações por e-mail e push.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery, UUID> {
}

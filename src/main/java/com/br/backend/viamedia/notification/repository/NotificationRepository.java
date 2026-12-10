package com.br.backend.viamedia.notification.repository;

import com.br.backend.viamedia.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repositório das notificações. A escrita usa a entidade {@link Notification}; as consultas de leitura e a marcação em
 * massa estão em {@link NotificationCustomRepository}, implementadas com SQL nativo em {@link NotificationRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface NotificationRepository extends JpaRepository<Notification, UUID>, NotificationCustomRepository {

	Optional<Notification> findByIdAndUserId(UUID id, UUID userId);

}

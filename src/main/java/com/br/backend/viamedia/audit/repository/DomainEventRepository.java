package com.br.backend.viamedia.audit.repository;

import com.br.backend.viamedia.audit.entity.DomainEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos eventos de negócio (atividade das campanhas).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public interface DomainEventRepository extends JpaRepository<DomainEvent, UUID> {
}

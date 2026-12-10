package com.br.backend.viamedia.fleet.repository;

import com.br.backend.viamedia.fleet.entity.FleetInvitation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos links de convite das frotas. A escrita usa a entidade {@link FleetInvitation}; as consultas de
 * leitura estão em {@link FleetInvitationCustomRepository}, implementadas com SQL nativo em
 * {@link FleetInvitationRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public interface FleetInvitationRepository extends JpaRepository<FleetInvitation, UUID>, FleetInvitationCustomRepository {
}

package com.br.backend.viamedia.fleet.repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura dos links de convite das frotas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public interface FleetInvitationCustomRepository {

	Optional<UUID> findIdByTokenHash(String tokenHash);

}

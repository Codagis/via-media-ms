package com.br.backend.viamedia.organization.repository;

import com.br.backend.viamedia.organization.dto.IbanRequestDto;

import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura dos pedidos de IBAN.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface IbanRequestCustomRepository {

	Optional<UUID> findIdAwaitingProof(UUID organizationId);

	Optional<IbanRequestDto> findLatest(UUID organizationId);

	boolean existsPending(UUID organizationId);

}

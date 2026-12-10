package com.br.backend.viamedia.fleet.repository;

import com.br.backend.viamedia.fleet.dto.VehicleRequestRowDto;
import com.br.backend.viamedia.fleet.enums.VehicleRequestStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura dos pedidos de inclusão de modelo.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface VehicleRequestCustomRepository {

	List<VehicleRequestRowDto> findRows(Optional<UUID> organizationId, Optional<VehicleRequestStatus> status);

	Optional<VehicleRequestRowDto> findRow(UUID requestId);

	boolean existsPending(UUID organizationId, String brand, String model);

}

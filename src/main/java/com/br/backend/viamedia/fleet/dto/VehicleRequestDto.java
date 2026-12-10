package com.br.backend.viamedia.fleet.dto;

import com.br.backend.viamedia.fleet.enums.UberCategory;
import com.br.backend.viamedia.fleet.enums.VehicleRequestStatus;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Pedido de inclusão de um modelo no catálogo, como o vê quem pediu e a Via Media: a conta, quem pediu, a marca, o
 * modelo, a nota, o estado e, depois da decisão, as categorias da Uber com que entrou ou o motivo da recusa.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record VehicleRequestDto(UUID id, UUID organizationId, String organizationName, String requestedByName, String brand, String model,
		String note, VehicleRequestStatus status, Set<UberCategory> categories, String resolution, Instant createdAt, Instant resolvedAt) {
}

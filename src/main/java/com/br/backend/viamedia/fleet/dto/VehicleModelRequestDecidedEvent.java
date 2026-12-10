package com.br.backend.viamedia.fleet.dto;

import com.br.backend.viamedia.fleet.enums.VehicleRequestStatus;

import java.util.UUID;

/**
 * Evento publicado quando a Via Media decide um pedido de inclusão de modelo: é o ponto de disparo do aviso a quem
 * pediu (RNF-09).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record VehicleModelRequestDecidedEvent(UUID requestId, UUID organizationId, UUID requestedBy, String brand, String model,
		VehicleRequestStatus status) {
}

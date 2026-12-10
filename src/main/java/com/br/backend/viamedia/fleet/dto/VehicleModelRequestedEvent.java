package com.br.backend.viamedia.fleet.dto;

import java.util.UUID;

/**
 * Evento publicado quando uma conta pede a inclusão de um modelo no catálogo: é o ponto de disparo do aviso à
 * administração da Via Media (RNF-09).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record VehicleModelRequestedEvent(UUID requestId, UUID organizationId, String brand, String model) {
}

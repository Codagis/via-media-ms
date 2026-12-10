package com.br.backend.viamedia.identity.dto;

import java.util.UUID;

/**
 * Conta encerrada a pedido da própria pessoa, para os avisos (RNF-09) e para quem precise de reagir ao encerramento.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record AccountClosedEvent(UUID userId, UUID organizationId, boolean organizationClosed) {
}

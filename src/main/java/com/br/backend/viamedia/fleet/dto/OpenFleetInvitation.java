package com.br.backend.viamedia.fleet.dto;

import java.util.UUID;

/**
 * Link de convite de uma frota que ainda se pode usar: o id do convite, a frota e o e-mail de contacto, quando foi
 * enviado por e-mail.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public record OpenFleetInvitation(UUID id, UUID fleetOrgId, String contactEmail) {
}

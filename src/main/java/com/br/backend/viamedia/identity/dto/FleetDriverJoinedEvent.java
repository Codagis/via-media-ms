package com.br.backend.viamedia.identity.dto;

import java.util.UUID;

/**
 * Um motorista registou-se pelo link de convite de uma frota. Publicado depois de gravado, para avisar os gestores
 * da frota (RNF-09).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public record FleetDriverJoinedEvent(UUID fleetOrgId, UUID driverId, String driverName, boolean ownCar) {
}

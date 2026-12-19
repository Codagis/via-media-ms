package com.br.backend.viamedia.identity.dto;

import java.util.UUID;

/**
 * Aviso de que uma empresa de publicidade registou uma marca cliente, que aguarda validação pela Via Media (T-02.05,
 * T-08.02). É publicado depois de a marca e o seu utilizador estarem gravados; os avisos à Operações Via Media
 * (RNF-09) ouvem-no para notificar a equipa.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
public record ClientBrandRegisteredEvent(UUID organizationId, UUID agencyOrgId, String organizationName, UUID registeredBy) {
}

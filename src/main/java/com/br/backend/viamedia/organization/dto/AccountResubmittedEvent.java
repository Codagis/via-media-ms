package com.br.backend.viamedia.organization.dto;

import com.br.backend.viamedia.organization.enums.OrganizationType;

import java.util.UUID;

/**
 * Uma conta recusada corrigiu os dados e pediu nova análise: ponto de disparo do aviso às Operações (RNF-09).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record AccountResubmittedEvent(UUID organizationId, OrganizationType type, String name, UUID resubmittedBy) {
}

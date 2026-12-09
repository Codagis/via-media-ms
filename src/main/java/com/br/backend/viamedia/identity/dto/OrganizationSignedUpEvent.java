package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.organization.enums.OrganizationType;

import java.util.UUID;

/**
 * Aviso de que uma empresa criou conta sozinha e aguarda validação. É publicado depois de a conta estar gravada;
 * os avisos à Operações Via Media (RNF-09) ouvem-no para notificar a equipa.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public record OrganizationSignedUpEvent(
		UUID organizationId,
		OrganizationType type,
		String organizationName,
		boolean directBrand) {
}

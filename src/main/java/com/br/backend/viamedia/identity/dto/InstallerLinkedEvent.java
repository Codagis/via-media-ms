package com.br.backend.viamedia.identity.dto;

import java.util.UUID;

/**
 * Aviso de que uma empresa de publicidade passou a trabalhar com uma empresa instaladora que já existia (T-02.06). É
 * publicado depois de gravada a ligação; os avisos (RNF-09) ouvem-no para notificar o instalador.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
public record InstallerLinkedEvent(UUID installerOrgId, UUID agencyOrgId, UUID linkedBy) {
}

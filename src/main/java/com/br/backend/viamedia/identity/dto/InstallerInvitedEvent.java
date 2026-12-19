package com.br.backend.viamedia.identity.dto;

import java.util.UUID;

/**
 * Aviso de que uma empresa de publicidade convidou uma empresa instaladora nova (T-02.06). É publicado depois de
 * gravado o convite e leva o caminho do link de ativação, para os avisos (RNF-09) o enviarem por e-mail ao instalador.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
public record InstallerInvitedEvent(UUID inviteId, UUID agencyOrgId, String email, String activationPath) {
}

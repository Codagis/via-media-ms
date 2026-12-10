package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.identity.enums.AccountInviteKind;

import java.util.UUID;

/**
 * Uma conta criada por convite foi ativada. Publicado depois de gravado, para avisar quem criou o convite (RNF-09).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public record AccountActivatedEvent(UUID inviteId, AccountInviteKind kind, UUID invitedBy, UUID organizationId, UUID userId, String userName) {
}

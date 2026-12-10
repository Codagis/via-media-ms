package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.organization.enums.AccountApproval;

import java.util.UUID;

/**
 * Resposta do registo por convite: a conta a que a pessoa ficou ligada, o estado da conta e o e-mail para onde
 * seguiu o link para confirmar o e-mail e definir a senha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public record ActivationDto(UUID organizationId, AccountApproval approval, String activationEmail) {
}

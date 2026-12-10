package com.br.backend.viamedia.organization.dto;

import com.br.backend.viamedia.organization.enums.AccountApproval;

import java.util.List;

/**
 * Estado da validação da conta para a página de estado: a decisão da Via Media, o motivo (só na conta recusada) e o
 * que ainda falta enviar.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record AccountStatusDto(AccountApproval approval, String approvalNote, List<AccountRequirementDto> pending) {
}

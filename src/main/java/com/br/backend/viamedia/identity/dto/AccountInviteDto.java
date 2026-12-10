package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.identity.enums.AccountInviteKind;
import com.br.backend.viamedia.identity.enums.UserRole;

import java.util.Set;

/**
 * O que o ecrã mostra ao abrir o link de ativação: o tipo de conta, os níveis de acesso, a empresa, a pessoa
 * convidada e quem convidou ({@code invitedBy}: a empresa de publicidade que cadastrou o instalador; nas outras
 * contas, vazio, porque foi a Via Media).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public record AccountInviteDto(AccountInviteKind kind, Set<UserRole> roles, String companyName, String name, String email, String phone,
		String invitedBy) {
}

package com.br.backend.viamedia.identity.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipo de conta criada pela administração (ou de instalador criado pela agência), ativada por link.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum AccountInviteKind implements DomainEnum {

	TEAM("Equipa Via Media", "Membro da equipa interna."),

	AGENCY("Empresa de publicidade", "Administrador de uma empresa de publicidade."),

	DIRECT_BRAND("Marca direta", "Marca que contrata diretamente a Via Media."),

	FLEET("Frota", "Gestor de uma empresa de frota."),

	INSTALLER("Instalador", "Instalador convidado por uma empresa de publicidade.");

	private final String label;

	private final String description;

}

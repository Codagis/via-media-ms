package com.br.backend.viamedia.identity.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipo de registo acompanhado no funil do painel de administração.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum SignupFunnelType implements DomainEnum {

	FLEET("Frota", "Registo de uma empresa de frota."),

	INDEPENDENT("Independente", "Registo de um motorista independente."),

	AGENCY("Empresa de publicidade", "Registo de uma empresa de publicidade.");

	private final String label;

	private final String description;

}

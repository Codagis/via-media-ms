package com.br.backend.viamedia.fleet.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Convite de uma frota a quem já tem conta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum FleetInviteKind implements DomainEnum {

	TRANSFER("Transferência", "O motorista muda de frota."),

	LINK("Ligação", "O independente passa a trabalhar também com a frota.");

	private final String label;

	private final String description;

}

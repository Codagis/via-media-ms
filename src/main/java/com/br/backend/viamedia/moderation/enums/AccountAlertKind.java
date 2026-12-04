package com.br.backend.viamedia.moderation.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Gravidade de um alerta enviado a uma conta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum AccountAlertKind implements DomainEnum {

	WARNING("Aviso", "Risco de suspensão se o comportamento se repetir."),

	BLOCK("Bloqueio", "Bloqueio definitivo da conta.");

	private final String label;

	private final String description;

}

package com.br.backend.viamedia.identity.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Ponto onde ficou um registo começado na página pública.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum SignupStep implements DomainEnum {

	STARTED("Iniciado", "A pessoa começou o registo."),

	ERROR("Com erro", "O registo parou num erro."),

	DONE("Concluído", "O registo foi terminado.");

	private final String label;

	private final String description;

}

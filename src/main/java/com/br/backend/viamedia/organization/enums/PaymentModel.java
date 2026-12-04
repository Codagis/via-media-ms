package com.br.backend.viamedia.organization.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Quem recebe o pagamento de uma campanha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum PaymentModel implements DomainEnum {

	DIRECT("Direto", "O próprio participante independente recebe."),

	VIA_FLEET("Pela frota", "A frota recebe e depois repassa ao motorista.");

	private final String label;

	private final String description;

}

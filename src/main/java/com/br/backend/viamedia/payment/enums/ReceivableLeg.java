package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Sentido de um valor a receber entre empresas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum ReceivableLeg implements DomainEnum {

	BRAND_TO_AGENCY("Marca para agência", "A marca paga à empresa de publicidade."),

	AGENCY_TO_PLATFORM("Agência para Via Media", "A empresa de publicidade paga à Via Media.");

	private final String label;

	private final String description;

}

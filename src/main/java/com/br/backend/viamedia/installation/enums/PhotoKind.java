package com.br.backend.viamedia.installation.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Momento em que a fotografia foi tirada.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum PhotoKind implements DomainEnum {

	PRE_INSTALL("Antes da instalação", "Estado da viatura antes de aplicar o vinil."),

	POST_INSTALL("Depois da instalação", "Vinil aplicado."),

	DAMAGE("Dano", "Registo de um dano na viatura."),

	PRE_REMOVAL("Antes da remoção", "Estado do vinil antes de o retirar."),

	POST_REMOVAL("Depois da remoção", "Viatura depois de retirado o vinil."),

	PAYMENT_PROOF("Comprovativo de pagamento", "Fotografia de um comprovativo de pagamento.");

	private final String label;

	private final String description;

}

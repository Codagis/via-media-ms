package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Decisão da agência sobre o recibo de um participante que ela própria paga (pacote "só plataforma").
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum AgencyPaymentDecision implements DomainEnum {

	OK("Aceitar", "O recibo está certo e fica pronto a pagar."),

	PAY("Pagar", "A agência fez a transferência ao participante."),

	REJECT("Recusar", "O recibo está errado: o participante reenvia no mesmo pedido.");

	private final String label;

	private final String description;

}

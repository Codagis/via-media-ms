package com.br.backend.viamedia.campaign.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Forma de pagamento aos participantes: uma única vez numa data, ou todos os meses num dia fixo.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum PaymentPlanKind implements DomainEnum {

	SINGLE("Pagamento único", "Pago uma vez, numa data definida.", false),

	MONTHLY("Pagamento mensal", "Pago todos os meses, num dia fixo entre 1 e 31.", true);

	private final String label;

	private final String description;

	private final boolean recurring;

}

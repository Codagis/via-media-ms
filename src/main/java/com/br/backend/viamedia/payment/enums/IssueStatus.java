package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Estado da conversa sobre um problema de pagamento.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum IssueStatus implements DomainEnum {

	OPEN("Aberto", "À espera de resposta de quem pagou.", false),

	ANSWERED("Respondido", "Quem pagou respondeu.", false),

	ESCALATED("Escalado", "A Via Media está a acompanhar.", false),

	RESOLVED("Resolvido", "Problema encerrado.", true);

	private final String label;

	private final String description;

	private final boolean closed;

}

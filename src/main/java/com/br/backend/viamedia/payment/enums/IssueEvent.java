package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Mensagem automática do sistema na conversa sobre um problema de pagamento.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum IssueEvent implements DomainEnum {

	ESCALATED("Escalado", "A Via Media foi chamada a ajudar."),

	RESOLVED("Resolvido", "O problema foi dado como resolvido."),

	REJECTED("Recusado", "O documento fiscal foi recusado."),

	RESENT("Reenviado", "O pagamento ou o documento foi reenviado.");

	private final String label;

	private final String description;

}

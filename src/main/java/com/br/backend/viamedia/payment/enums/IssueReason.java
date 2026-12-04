package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Motivo de um problema com um pagamento.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum IssueReason implements DomainEnum {

	NOT_RECEIVED("Não recebido", "O valor não chegou."),

	WRONG_AMOUNT("Valor errado", "O valor recebido não está certo."),

	RECEIPT_REJECTED("Documento recusado", "O documento fiscal foi recusado."),

	OTHER("Outro", "Outro motivo, descrito na conversa.");

	private final String label;

	private final String description;

}

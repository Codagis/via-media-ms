package com.br.backend.viamedia.payment.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Parte que escreve na conversa sobre um problema de pagamento e o estado em que a conversa fica depois.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum IssueSide implements DomainEnum {

	REPORTER("Quem reportou", "Quem abriu o problema.", IssueStatus.OPEN),

	PAYER("Quem pagou", "A parte responsável pelo pagamento.", IssueStatus.ANSWERED),

	PLATFORM("Via Media", "A Via Media, chamada a ajudar.", IssueStatus.ESCALATED);

	private final String label;

	private final String description;

	private final IssueStatus statusAfterReply;

}

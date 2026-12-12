package com.br.backend.viamedia.payment.dto;

import java.util.List;

/**
 * Problema de pagamento aberto na conversa: a linha da lista e as mensagens, da mais antiga para a mais recente.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
public record PaymentIssueDetailDto(PaymentIssueDto issue, List<PaymentIssueMessageDto> messages) {

	public PaymentIssueDetailDto {
		messages = List.copyOf(messages);
	}

}

package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.payment.enums.IssueKind;
import com.br.backend.viamedia.payment.enums.IssueReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Abrir um problema com um pagamento: o tipo e o id do pagamento, o motivo e a descrição (obrigatória no motivo
 * «outro»), que fica como primeira mensagem da conversa.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
public record ReportPaymentIssueRequest(
		@NotNull(message = "Indique o tipo de pagamento.") IssueKind kind,
		@NotNull(message = "Indique o pagamento.") UUID id,
		@NotNull(message = "Escolha o problema.") IssueReason reason,
		@Size(max = 2000, message = "A descrição pode ter até 2000 caracteres.") String note) {
}

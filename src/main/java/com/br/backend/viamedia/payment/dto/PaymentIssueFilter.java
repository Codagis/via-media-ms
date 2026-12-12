package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.payment.enums.IssueKind;

/**
 * Filtros da lista de problemas: só os resolvidos ({@code true}), só os por resolver ({@code false}) ou todos
 * ({@code null}), e o tipo de pagamento (todos quando vazio).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 11/12/2026
 */
public record PaymentIssueFilter(Boolean resolved, IssueKind kind) {
}

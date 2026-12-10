package com.br.backend.viamedia.moderation.dto;

import java.util.List;

/**
 * Página da conta bloqueada (só consulta): o motivo do bloqueio, os alertas e bloqueios recebidos, o que ainda tem por
 * receber e as últimas notificações.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record BlockedAccountDto(String reason, List<AccountAlertDto> alerts, PendingPaymentsDto pendingPayments, List<HistoryEntryDto> history) {
}

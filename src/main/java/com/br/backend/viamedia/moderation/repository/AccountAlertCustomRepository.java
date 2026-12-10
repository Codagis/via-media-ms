package com.br.backend.viamedia.moderation.repository;

import com.br.backend.viamedia.moderation.dto.AccountAlertRowDto;
import com.br.backend.viamedia.moderation.dto.HistoryEntryDto;
import com.br.backend.viamedia.moderation.dto.PendingPaymentsDto;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura da página da conta bloqueada: os alertas da pessoa, o motivo do bloqueio, os pagamentos por
 * receber da conta e as últimas notificações.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface AccountAlertCustomRepository {

	List<AccountAlertRowDto> findOfUser(UUID userId);

	Optional<AccountAlertRowDto> findOfUser(UUID alertId, UUID userId);

	Optional<String> findStatusReason(UUID userId);

	PendingPaymentsDto findPendingPayments(UUID organizationId);

	List<HistoryEntryDto> findRecentNotifications(UUID userId, int limit);

}

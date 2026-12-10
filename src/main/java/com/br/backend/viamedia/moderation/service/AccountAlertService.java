package com.br.backend.viamedia.moderation.service;

import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.moderation.dto.AccountAlertDto;
import com.br.backend.viamedia.moderation.dto.BlockedAccountDto;
import com.br.backend.viamedia.moderation.entity.AccountAlert;
import com.br.backend.viamedia.moderation.repository.AccountAlertRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Alertas e bloqueios do lado de quem os recebe (T-00.05): a página da conta bloqueada, só de consulta, e o registo
 * de que a pessoa abriu o aviso, que fica como prova de que o viu. Cada pessoa só lê e marca os seus avisos: os de
 * outra pessoa respondem 404.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class AccountAlertService {

	private static final int HISTORY_SIZE = 15;

	private static final String NOT_FOUND = "Alerta não encontrado.";

	private final AccountAlertRepository alerts;

	@Transactional(readOnly = true)
	public BlockedAccountDto blockedAccount(UUID userId, UUID organizationId) {
		List<AccountAlertDto> received = alerts.findOfUser(userId).stream().map(AccountAlertDto::of).toList();
		return new BlockedAccountDto(alerts.findStatusReason(userId).orElse(""), received, alerts.findPendingPayments(organizationId),
				alerts.findRecentNotifications(userId, HISTORY_SIZE));
	}

	@Transactional
	public AccountAlertDto markSeen(UUID alertId, UUID userId) {
		AccountAlert alert = alerts.findById(alertId)
				.filter(found -> found.getUserId().equals(userId))
				.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		alert.markSeen();
		alerts.saveAndFlush(alert);
		return alerts.findOfUser(alertId, userId).map(AccountAlertDto::of).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
	}

}

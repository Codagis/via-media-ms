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
 * Alertas e bloqueios do lado de quem os recebe (T-00.05 e T-01.04): a página da conta bloqueada, só de consulta, a
 * lista dos avisos, o registo de que a pessoa abriu o aviso, que fica como prova de que o viu, e o recurso. Cada pessoa
 * só lê, marca e recorre dos seus avisos: os de outra pessoa respondem 404.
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
		List<AccountAlertDto> received = myAlerts(userId);
		return new BlockedAccountDto(alerts.findStatusReason(userId).orElse(""), received, alerts.findPendingPayments(organizationId),
				alerts.findRecentNotifications(userId, HISTORY_SIZE));
	}

	@Transactional(readOnly = true)
	public List<AccountAlertDto> myAlerts(UUID userId) {
		return alerts.findOfUser(userId).stream().map(AccountAlertDto::of).toList();
	}

	@Transactional
	public AccountAlertDto markSeen(UUID alertId, UUID userId) {
		AccountAlert alert = ownAlert(alertId, userId);
		alert.markSeen();
		return save(alert);
	}

	@Transactional
	public AccountAlertDto appeal(UUID alertId, UUID userId, String text) {
		AccountAlert alert = ownAlert(alertId, userId);
		alert.markSeen();
		alert.submitAppeal(text.strip());
		return save(alert);
	}

	private AccountAlert ownAlert(UUID alertId, UUID userId) {
		return alerts.findById(alertId)
				.filter(found -> found.getUserId().equals(userId))
				.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
	}

	private AccountAlertDto save(AccountAlert alert) {
		alerts.saveAndFlush(alert);
		return alerts.findOfUser(alert.getId(), alert.getUserId()).map(AccountAlertDto::of).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
	}

}

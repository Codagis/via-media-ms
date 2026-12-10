package com.br.backend.viamedia.moderation.dto;

import com.br.backend.viamedia.moderation.enums.AccountAlertKind;
import com.br.backend.viamedia.organization.enums.OrganizationType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Um alerta ou bloqueio enviado pela Via Media a uma pessoa: o motivo, a mensagem, o prazo para corrigir (só no
 * alerta), quando a pessoa o viu, se ainda está em vigor e o recurso, se houver.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record AccountAlertDto(UUID id, UUID userId, String userName, String userEmail, String orgName, OrganizationType orgType, AccountAlertKind kind,
		String reason, String message, LocalDate deadline, Instant sentAt, String sentBy, Instant seenAt, boolean active, String closedNote,
		Instant closedAt, AccountAppealDto appeal) {

	public static AccountAlertDto of(AccountAlertRowDto row) {
		AccountAppealDto appeal = Optional.ofNullable(row.getAppealStatus())
				.map(status -> new AccountAppealDto(row.getAppealText(), row.getAppealAt(), status, row.getAppealAnswer(), row.getAppealDecidedAt(),
						row.getAppealDecidedBy()))
				.orElse(null);
		return new AccountAlertDto(row.getId(), row.getUserId(), row.getUserName(), row.getUserEmail(), row.getOrgName(), row.getOrgType(), row.getKind(),
				row.getReason(), row.getMessage(), row.getDeadline(), row.getSentAt(), row.getSentBy(), row.getSeenAt(), row.isActive(), row.getClosedNote(),
				row.getClosedAt(), appeal);
	}

}

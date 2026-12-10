package com.br.backend.viamedia.moderation.dto;

import com.br.backend.viamedia.moderation.enums.AccountAlertKind;
import com.br.backend.viamedia.moderation.enums.AppealStatus;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Linha da consulta de um alerta ou bloqueio, com a pessoa, a conta, quem o enviou e o recurso. Preenchido pelo
 * {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Data
public class AccountAlertRowDto {

	private UUID id;

	private UUID userId;

	private String userName;

	private String userEmail;

	private String orgName;

	private OrganizationType orgType;

	private AccountAlertKind kind;

	private String reason;

	private String message;

	private LocalDate deadline;

	private Instant sentAt;

	private String sentBy;

	private Instant seenAt;

	private boolean active;

	private String closedNote;

	private Instant closedAt;

	private String appealText;

	private Instant appealAt;

	private AppealStatus appealStatus;

	private String appealAnswer;

	private Instant appealDecidedAt;

	private String appealDecidedBy;

}

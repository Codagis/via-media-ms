package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.enums.UserStatus;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Linha da listagem de pessoas na administração: identificação, conta, níveis de acesso, estado, segundo fator e se já está ligada ao Keycloak. Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Data
public class UserSummaryDto {

	private UUID id;

	private String name;

	private String email;

	private UUID organizationId;

	private String organizationName;

	private List<UserRole> roles;

	private UserStatus status;

	private boolean mfaEnabled;

	private boolean identityLinked;

	private Instant createdAt;

}

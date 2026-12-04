package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.enums.UserStatus;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Perfil da pessoa autenticada: dados pessoais, conta a que pertence, níveis de acesso e estado do segundo fator. Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Data
public class UserProfileDto {

	private UUID id;

	private String name;

	private String email;

	private String phone;

	private UUID organizationId;

	private String organizationName;

	private OrganizationType organizationType;

	private List<UserRole> roles;

	private UserStatus status;

	private boolean mfaEnabled;

	private Instant lastLoginAt;

	private Instant createdAt;

}

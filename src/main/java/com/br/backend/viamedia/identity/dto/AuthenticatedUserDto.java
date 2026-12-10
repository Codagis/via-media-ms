package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.enums.UserStatus;
import lombok.Data;

import java.util.List;
import java.util.UUID;

/**
 * Dados mínimos da pessoa autenticada, lidos a cada pedido a partir do {@code sub} do token: conta, estado, níveis de acesso e preferência de segundo fator. Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Data
public class AuthenticatedUserDto {

	private UUID id;

	private UUID organizationId;

	private String subject;

	private String name;

	private String email;

	private UserStatus status;

	private String statusReason;

	private List<UserRole> roles;

	private boolean mfaEnabled;

}

package com.br.backend.viamedia.identity.dto;

import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.enums.UserStatus;
import com.br.backend.viamedia.organization.enums.AccountApproval;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Perfil da pessoa autenticada: dados pessoais, conta a que pertence, níveis de acesso e estado do segundo fator.
 * Traz também o estado da conta para a faixa de aviso: a validação da conta ({@code approval}, com o motivo só quando
 * recusada), o motivo do bloqueio ({@code statusReason}) e se falta aceitar a versão em vigor dos termos de uso e da
 * política de privacidade ({@code termsAcceptanceRequired}). Preenchido pelo {@code BeanPropertyRowMapper} a partir
 * dos aliases da consulta.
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

	private AccountApproval approval;

	private String approvalNote;

	private boolean directBrand;

	private List<UserRole> roles;

	private UserStatus status;

	private String statusReason;

	private boolean termsAcceptanceRequired;

	private boolean mfaEnabled;

	private Instant lastLoginAt;

	private Instant createdAt;

}

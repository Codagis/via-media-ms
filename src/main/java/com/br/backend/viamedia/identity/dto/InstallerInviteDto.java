package com.br.backend.viamedia.identity.dto;

import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Convite de ativação por aceitar de uma empresa instaladora nova, enviado por uma empresa de publicidade (T-02.06):
 * os dados da empresa e da pessoa, a validade e quem o criou. O link não aparece: só o resumo do token é guardado.
 * Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@Data
public class InstallerInviteDto {

	private UUID id;

	private String companyName;

	private String nif;

	private String name;

	private String email;

	private String phone;

	private Instant expiresAt;

	private String createdByName;

	private Instant createdAt;

}

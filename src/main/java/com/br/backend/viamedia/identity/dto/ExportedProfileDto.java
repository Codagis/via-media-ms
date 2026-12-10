package com.br.backend.viamedia.identity.dto;

import lombok.Data;

import java.time.Instant;

/**
 * Os dados pessoais da exportação RGPD (US-22.02): contacto, NIF, conta, estado, datas e preferências. Preenchido pelo
 * {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Data
public class ExportedProfileDto {

	private String name;

	private String email;

	private String phone;

	private String taxNumber;

	private String ownCarIban;

	private String organizationName;

	private String organizationType;

	private String status;

	private boolean notifyNewCampaigns;

	private boolean notifyMarketing;

	private Instant createdAt;

	private Instant lastLoginAt;

}

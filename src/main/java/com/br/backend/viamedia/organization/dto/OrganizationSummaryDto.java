package com.br.backend.viamedia.organization.dto;

import com.br.backend.viamedia.organization.enums.AccountApproval;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Resumo de uma conta (empresa ou pessoa): tipo, nome, NIF, contacto e estado da validação pela Via Media. Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Data
public class OrganizationSummaryDto {

	private UUID id;

	private OrganizationType type;

	private String name;

	private String taxNumber;

	private String email;

	private AccountApproval approval;

	private Instant createdAt;

}

package com.br.backend.viamedia.organization.dto;

import com.br.backend.viamedia.organization.enums.AccountApproval;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Dados da empresa da pessoa autenticada (T-01.05): identificação, morada, responsável, estado da validação (com o
 * motivo só quando recusada), o IBAN validado (mascarado) e o pedido de alteração do IBAN mais recente. Preenchido
 * pelo {@code BeanPropertyRowMapper} a partir dos aliases da consulta; o pedido de IBAN vem de outra consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
@Data
public class CompanyDto {

	private UUID id;

	private OrganizationType type;

	private String name;

	private String taxNumber;

	private String email;

	private String address;

	private String postalCode;

	private String district;

	private String municipality;

	private String managerName;

	private String managerEmail;

	private String managerPhone;

	private AccountApproval approval;

	private String approvalNote;

	private String iban;

	private Instant createdAt;

	private IbanRequestDto ibanRequest;

}

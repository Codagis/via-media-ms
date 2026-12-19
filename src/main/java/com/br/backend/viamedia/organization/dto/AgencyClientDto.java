package com.br.backend.viamedia.organization.dto;

import com.br.backend.viamedia.organization.enums.AccountApproval;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Marca cliente de uma empresa de publicidade (T-02.05): identificação, morada, contacto, estado da validação pela Via
 * Media (com o motivo só quando recusada) e quantas campanhas a agência tem para ela. Preenchido pelo
 * {@code BeanPropertyRowMapper} a partir dos aliases da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@Data
public class AgencyClientDto {

	private UUID id;

	private String name;

	private String nif;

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

	private long campaigns;

	private Instant createdAt;

}

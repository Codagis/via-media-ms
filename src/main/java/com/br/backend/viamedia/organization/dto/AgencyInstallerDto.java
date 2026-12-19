package com.br.backend.viamedia.organization.dto;

import com.br.backend.viamedia.organization.enums.AccountApproval;
import lombok.Data;

import java.util.List;
import java.util.UUID;

/**
 * Empresa instaladora ligada a uma empresa de publicidade (T-02.06): identificação, contacto, estado da
 * validação e os nomes das pessoas que entram com ela. Preenchido pelo {@code BeanPropertyRowMapper} a partir dos
 * aliases da consulta; os nomes das pessoas vêm de outra consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@Data
public class AgencyInstallerDto {

	private UUID id;

	private String name;

	private String nif;

	private String email;

	private String managerName;

	private String managerPhone;

	private AccountApproval approval;

	private List<String> users = List.of();

}

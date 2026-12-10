package com.br.backend.viamedia.organization.dto;

import com.br.backend.viamedia.organization.enums.AccountRequirement;
import lombok.Data;

import java.util.UUID;

/**
 * Linha da consulta do que falta enviar numa conta. Preenchido pelo {@code BeanPropertyRowMapper} a partir dos aliases
 * da consulta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Data
public class AccountRequirementRowDto {

	private AccountRequirement requirement;

	private UUID vehicleId;

	private String plate;

	private String rejectionNote;

}

package com.br.backend.viamedia.organization.dto;

import com.br.backend.viamedia.organization.enums.AccountRequirement;

import java.util.UUID;

/**
 * Uma coisa que falta enviar: o código, o nome e a instrução a mostrar, o veículo (só no certificado de matrícula) e o
 * motivo, quando o último envio foi recusado pela Via Media.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record AccountRequirementDto(AccountRequirement code, String label, String description, UUID vehicleId, String plate, String rejectionNote) {

	public static AccountRequirementDto of(AccountRequirementRowDto row) {
		AccountRequirement requirement = row.getRequirement();
		return new AccountRequirementDto(requirement, requirement.getLabel(), requirement.getDescription(), row.getVehicleId(), row.getPlate(),
				row.getRejectionNote());
	}

}

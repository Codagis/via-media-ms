package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.VatRegime;
import lombok.Data;

import java.util.UUID;

/**
 * Carros instalados de um participante numa campanha, com o tipo de conta e o regime de IVA, para somar o que a agência
 * paga à Via Media em cada prestação. Preenchido pelo {@code BeanPropertyRowMapper}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Data
public class BillableVehicleRowDto {

	private UUID organizationId;

	private OrganizationType type;

	private VatRegime vatRegime;

	private int vehicles;

}

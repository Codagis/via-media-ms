package com.br.backend.viamedia.payment.dto;

import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.VatRegime;
import lombok.Data;

import java.util.UUID;

/**
 * Conta que recebe (T-04.04): tipo, IBAN validado e regime de IVA. Preenchido pelo {@code BeanPropertyRowMapper}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 24/12/2026
 */
@Data
public class BeneficiaryRowDto {

	private UUID id;

	private String name;

	private OrganizationType type;

	private String iban;

	private VatRegime vatRegime;

}

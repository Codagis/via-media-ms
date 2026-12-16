package com.br.backend.viamedia.campaign.dto;

import java.math.BigDecimal;
import lombok.Data;

/**
 * Concelho percorrido pelos carros da campanha, com os quilómetros somados e o número de matrículas que lá passaram.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class KmByMunicipalityRowDto {

	private String municipality;

	private BigDecimal km;

	private int vehicles;

}

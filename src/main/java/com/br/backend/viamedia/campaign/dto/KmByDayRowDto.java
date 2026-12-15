package com.br.backend.viamedia.campaign.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;

/**
 * Quilómetros de todos os carros da campanha num dia.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class KmByDayRowDto {

	private LocalDate date;

	private BigDecimal km;

}

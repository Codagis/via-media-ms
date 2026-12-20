package com.br.backend.viamedia.campaign.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * Totais das campanhas de uma empresa de publicidade, tal como saem da base: carros que faltaram e que apareceram na
 * instalação, horas médias entre a publicação e o preenchimento, carros a rodar e km acumulados.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 20/12/2026
 */
@Data
public class AgencyOverviewRowDto {

	private long noShows;

	private long showedUp;

	private Double avgFillHours;

	private long activeVehicles;

	private BigDecimal kmTotal;

}

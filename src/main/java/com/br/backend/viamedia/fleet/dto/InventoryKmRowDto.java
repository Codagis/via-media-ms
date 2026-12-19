package com.br.backend.viamedia.fleet.dto;

import com.br.backend.viamedia.commons.enums.VehicleCategory;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Km históricos por zona: o total de km das participações com km registados, agrupado pelo distrito e concelho de origem
 * do carro e pela categoria em que participou, e o número dessas participações (para a média por participação).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@Data
public class InventoryKmRowDto {

	private String district;

	private String municipality;

	private VehicleCategory category;

	private BigDecimal km;

	private long participations;

}

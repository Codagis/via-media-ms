package com.br.backend.viamedia.fleet.dto;

import com.br.backend.viamedia.commons.enums.VehicleCategory;
import lombok.Data;

/**
 * Uma linha do inventário potencial: quantos carros ativos, de contas aprovadas, há num concelho e numa categoria. Um
 * carro conta em cada categoria que faz. Nunca leva matrículas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@Data
public class InventoryRowDto {

	private String district;

	private String municipality;

	private VehicleCategory category;

	private long count;

}

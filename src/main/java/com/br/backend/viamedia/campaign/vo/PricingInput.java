package com.br.backend.viamedia.campaign.vo;

import com.br.backend.viamedia.campaign.enums.ApplicationType;
import com.br.backend.viamedia.campaign.enums.VinylSize;
import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.commons.vo.DateRange;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * Dados de que a sugestão de preço precisa: o valor por mês indicado (opcional), as categorias, os distritos
 * das zonas, o período, os locais de aplicação, o tamanho do vinil e o número de carros.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record PricingInput(
		BigDecimal monthlyAmount,
		Set<VehicleCategory> categories,
		List<String> districts,
		DateRange period,
		Set<ApplicationType> applicationTypes,
		VinylSize vinylSize,
		int vehicles) {
}

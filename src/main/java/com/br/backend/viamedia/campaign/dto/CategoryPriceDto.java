package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.commons.enums.VehicleCategory;

import java.math.BigDecimal;

/**
 * Valor por carro, na campanha inteira, calculado para uma categoria.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record CategoryPriceDto(VehicleCategory category, BigDecimal perVehicle) {
}

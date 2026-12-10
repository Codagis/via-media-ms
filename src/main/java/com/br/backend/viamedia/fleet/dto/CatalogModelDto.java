package com.br.backend.viamedia.fleet.dto;

import com.br.backend.viamedia.commons.enums.VehicleCategory;

import java.util.Set;

/**
 * Um modelo aceite e as categorias de campanha que faz (Comfort e Black da Uber contam como Premium).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record CatalogModelDto(String model, Set<VehicleCategory> categories) {
}

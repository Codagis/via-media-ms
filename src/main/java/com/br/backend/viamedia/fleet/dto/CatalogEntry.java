package com.br.backend.viamedia.fleet.dto;

import com.br.backend.viamedia.commons.enums.VehicleCategory;

import java.util.Set;

/**
 * Um modelo encontrado no catálogo, com a marca e o modelo escritos como no catálogo e as categorias de campanha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record CatalogEntry(String brand, String model, Set<VehicleCategory> categories) {
}

package com.br.backend.viamedia.fleet.dto;

import java.util.List;

/**
 * Uma marca do catálogo com os seus modelos, para as listas de marca e modelo dos formulários de veículo.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record CatalogBrandDto(String brand, List<CatalogModelDto> models) {
}

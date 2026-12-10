package com.br.backend.viamedia.fleet.repository;

import com.br.backend.viamedia.fleet.dto.CatalogModelRowDto;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura do catálogo de modelos aceites.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface CatalogModelCustomRepository {

	List<CatalogModelRowDto> findAllOrdered();

	Optional<CatalogModelRowDto> findModel(String brand, String model);

	Optional<UUID> findIdByName(String brand, String model);

}

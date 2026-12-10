package com.br.backend.viamedia.fleet.repository;

import com.br.backend.viamedia.fleet.entity.CatalogModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório do catálogo de modelos aceites. As consultas de leitura estão em {@link CatalogModelCustomRepository},
 * implementadas com SQL nativo em {@link CatalogModelRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface CatalogModelRepository extends JpaRepository<CatalogModel, UUID>, CatalogModelCustomRepository {
}

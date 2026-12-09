package com.br.backend.viamedia.locality.repository;

import com.br.backend.viamedia.locality.entity.District;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos distritos e dos seus concelhos. As consultas de leitura estão em {@link DistrictCustomRepository},
 * implementadas com SQL nativo em {@link DistrictRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public interface DistrictRepository extends JpaRepository<District, UUID>, DistrictCustomRepository {
}

package com.br.backend.viamedia.fleet.repository;

import com.br.backend.viamedia.fleet.entity.VehicleRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos pedidos de inclusão de modelo. As consultas de leitura estão em
 * {@link VehicleRequestCustomRepository}, implementadas com SQL nativo em {@link VehicleRequestRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface VehicleRequestRepository extends JpaRepository<VehicleRequest, UUID>, VehicleRequestCustomRepository {
}

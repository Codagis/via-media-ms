package com.br.backend.viamedia.fleet.repository;

import com.br.backend.viamedia.fleet.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos veículos. As consultas de leitura estão em {@link VehicleCustomRepository}, implementadas com SQL
 * nativo em {@link VehicleRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface VehicleRepository extends JpaRepository<Vehicle, UUID>, VehicleCustomRepository {
}

package com.br.backend.viamedia.fleet.repository;

import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.fleet.dto.InventoryKmRowDto;
import com.br.backend.viamedia.fleet.dto.InventoryRowDto;

import java.util.List;
import java.util.UUID;

/**
 * Consultas de leitura dos veículos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface VehicleCustomRepository {

	boolean existsByPlate(String plate);

	boolean isOwnedBy(UUID vehicleId, UUID organizationId);

	List<UUID> findUnclassifiedIds(String brand, String model);

	List<InventoryRowDto> findInventory(String district, VehicleCategory category);

	List<InventoryKmRowDto> findKmByZone();

}

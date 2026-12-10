package com.br.backend.viamedia.fleet.service;

import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.commons.vo.LicensePlate;
import com.br.backend.viamedia.fleet.dto.CatalogEntry;
import com.br.backend.viamedia.fleet.dto.VehicleRegistration;
import com.br.backend.viamedia.fleet.entity.Vehicle;
import com.br.backend.viamedia.fleet.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

/**
 * Registo de veículos: diz se uma matrícula já está em uso e de quem é um veículo, regista o veículo por validar
 * ({@code PENDING_DOCS}) com o seu condutor e as categorias de campanha do catálogo, e classifica os veículos que
 * esperavam pela inclusão do seu modelo no catálogo (sem os que já passaram da idade máxima).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class VehicleRegistrationService {

	private final VehicleRepository vehicles;

	@Transactional(readOnly = true)
	public boolean isPlateTaken(LicensePlate plate) {
		return vehicles.existsByPlate(plate.value());
	}

	@Transactional(readOnly = true)
	public boolean isOwnedBy(UUID vehicleId, UUID organizationId) {
		return vehicles.isOwnedBy(vehicleId, organizationId);
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public UUID register(UUID ownerOrgId, UUID driverId, VehicleRegistration registration) {
		Vehicle vehicle = new Vehicle(ownerOrgId, registration.plate(), registration.specification(), registration.locality());
		vehicle.relocate(registration.locality(), registration.habitualZone());
		registration.catalogEntry().map(CatalogEntry::categories).filter(categories -> !categories.isEmpty()).ifPresent(vehicle::classify);
		vehicle.assignDriver(driverId);
		return vehicles.saveAndFlush(vehicle).getId();
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void classifyAddedModel(String brand, String model, Set<VehicleCategory> categories) {
		vehicles.findAllById(vehicles.findUnclassifiedIds(brand, model)).stream()
				.filter(vehicle -> !VehicleCatalogService.isTooOld(vehicle.getSpecification().manufactureYear()))
				.forEach(vehicle -> vehicle.classify(categories));
	}

}

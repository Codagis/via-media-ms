package com.br.backend.viamedia.fleet.controller;

import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.fleet.dto.InventoryKmRowDto;
import com.br.backend.viamedia.fleet.dto.InventoryRowDto;
import com.br.backend.viamedia.fleet.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Inventário potencial para a agência vender campanhas antes de as criar (T-02.07): carros ativos de contas aprovadas
 * por distrito, concelho e categoria, com filtros opcionais, e km históricos por zona. Só a agência.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'AGENCY_USER')")
public class InventoryController {

	private final InventoryService inventory;

	@GetMapping
	public List<InventoryRowDto> inventory(@RequestParam(required = false) String district, @RequestParam(required = false) VehicleCategory category) {
		return inventory.inventory(district, category);
	}

	@GetMapping("/km-average")
	public List<InventoryKmRowDto> kmByZone() {
		return inventory.kmByZone();
	}

}

package com.br.backend.viamedia.fleet.service;

import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.fleet.dto.InventoryKmRowDto;
import com.br.backend.viamedia.fleet.dto.InventoryRowDto;
import com.br.backend.viamedia.fleet.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Inventário potencial da rede (T-02.07): contagem de carros ativos de contas aprovadas por distrito, concelho e
 * categoria, e km históricos por zona. Só agregados: nunca matrículas nem quem conduz.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InventoryService {

	private final VehicleRepository vehicles;

	public List<InventoryRowDto> inventory(String district, VehicleCategory category) {
		return vehicles.findInventory(blankToNull(district), category);
	}

	public List<InventoryKmRowDto> kmByZone() {
		return vehicles.findKmByZone();
	}

	private static String blankToNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.strip();
	}

}

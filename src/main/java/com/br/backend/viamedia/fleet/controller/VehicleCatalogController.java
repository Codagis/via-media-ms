package com.br.backend.viamedia.fleet.controller;

import com.br.backend.viamedia.fleet.dto.BodyTypeDto;
import com.br.backend.viamedia.fleet.dto.CatalogBrandDto;
import com.br.backend.viamedia.fleet.service.VehicleCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

/**
 * Listas do formulário de veículo (cadastro do motorista independente e frota): as marcas e os modelos aceites, com as
 * categorias de campanha de cada modelo, e os tipos de carroçaria. Públicas e sem token, porque o cadastro também as
 * usa. O browser guarda as marcas uma hora (a Via Media pode incluir modelos a qualquer momento) e a carroçaria um dia.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@RestController
@RequestMapping("/api/v1/vehicle-catalog")
@RequiredArgsConstructor
public class VehicleCatalogController {

	private static final CacheControl ONE_DAY = CacheControl.maxAge(Duration.ofDays(1)).cachePublic();

	private static final CacheControl ONE_HOUR = CacheControl.maxAge(Duration.ofHours(1)).cachePublic();

	private final VehicleCatalogService catalog;

	@GetMapping
	public ResponseEntity<List<CatalogBrandDto>> brands() {
		return ResponseEntity.ok().cacheControl(ONE_HOUR).body(catalog.brands());
	}

	@GetMapping("/body-types")
	public ResponseEntity<List<BodyTypeDto>> bodyTypes() {
		return ResponseEntity.ok().cacheControl(ONE_DAY).body(catalog.bodyTypes());
	}

}

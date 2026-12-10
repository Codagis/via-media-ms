package com.br.backend.viamedia.fleet.service;

import com.br.backend.viamedia.commons.enums.VehicleCategory;
import com.br.backend.viamedia.fleet.dto.BodyTypeDto;
import com.br.backend.viamedia.fleet.dto.CatalogBrandDto;
import com.br.backend.viamedia.fleet.dto.CatalogEntry;
import com.br.backend.viamedia.fleet.dto.CatalogModelDto;
import com.br.backend.viamedia.fleet.dto.CatalogModelRowDto;
import com.br.backend.viamedia.fleet.enums.UberCategory;
import com.br.backend.viamedia.fleet.enums.VehicleBodyType;
import com.br.backend.viamedia.fleet.repository.CatalogModelRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Catálogo de modelos aceites (cópia da lista pública da Uber, mais os modelos incluídos pela Via Media): a lista de
 * marcas e modelos dos formulários, os tipos de carroçaria e as categorias de campanha de um carro. Comfort e Black da Uber contam como Premium,
 * e um carro com mais de {@value #MAXIMUM_AGE} anos não faz nenhuma categoria.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class VehicleCatalogService {

	public static final int MAXIMUM_AGE = 8;

	private static final String SEPARATOR = ",";

	private final CatalogModelRepository catalog;

	@Transactional(readOnly = true)
	public List<CatalogBrandDto> brands() {
		Map<String, List<CatalogModelDto>> byBrand = catalog.findAllOrdered().stream()
				.collect(Collectors.groupingBy(CatalogModelRowDto::getBrand, LinkedHashMap::new,
						Collectors.mapping(row -> new CatalogModelDto(row.getModel(), campaignCategories(row.getCategories())), Collectors.toList())));
		return byBrand.entrySet().stream().map(entry -> new CatalogBrandDto(entry.getKey(), entry.getValue())).toList();
	}

	public List<BodyTypeDto> bodyTypes() {
		return Arrays.stream(VehicleBodyType.values()).map(type -> new BodyTypeDto(type, type.getLabel())).toList();
	}

	@Transactional(readOnly = true)
	public Optional<CatalogEntry> find(String brand, String model) {
		return catalog.findModel(brand, model).map(row -> new CatalogEntry(row.getBrand(), row.getModel(), campaignCategories(row.getCategories())));
	}

	public static boolean isTooOld(short manufactureYear) {
		return Year.now().getValue() - manufactureYear > MAXIMUM_AGE;
	}

	private static Set<VehicleCategory> campaignCategories(String categories) {
		Set<VehicleCategory> campaign = EnumSet.noneOf(VehicleCategory.class);
		Arrays.stream(categories.split(SEPARATOR)).filter(code -> !code.isBlank()).map(UberCategory::valueOf).map(UberCategory::getCampaignCategory)
				.forEach(campaign::add);
		return campaign;
	}

}

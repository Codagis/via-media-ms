package com.br.backend.viamedia.locality.service;

import com.br.backend.viamedia.locality.dto.LocationDto;
import com.br.backend.viamedia.locality.dto.MunicipalityRowDto;
import com.br.backend.viamedia.locality.dto.PhoneCodeDto;
import com.br.backend.viamedia.locality.repository.DistrictRepository;
import com.br.backend.viamedia.locality.repository.PhoneCountryCodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Listas de referência dos formulários: os distritos com os seus concelhos e os indicativos de telefone, na ordem
 * em que se mostram. Diz também se um concelho pertence a um distrito, para validar as moradas e as localidades.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LocalityQueryService {

	private final DistrictRepository districts;

	private final PhoneCountryCodeRepository phoneCodes;

	public List<LocationDto> locations() {
		Map<String, List<String>> byDistrict = districts.findMunicipalities().stream()
				.collect(Collectors.groupingBy(MunicipalityRowDto::getDistrict, LinkedHashMap::new,
						Collectors.mapping(MunicipalityRowDto::getMunicipality, Collectors.toList())));
		return byDistrict.entrySet().stream()
				.map(entry -> new LocationDto(entry.getKey(), entry.getValue()))
				.toList();
	}

	public List<PhoneCodeDto> phoneCodes() {
		return phoneCodes.findOrdered();
	}

	public boolean isKnown(String district, String municipality) {
		return districts.existsMunicipality(district, municipality);
	}

}

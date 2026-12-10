package com.br.backend.viamedia.locality.repository;

import com.br.backend.viamedia.locality.dto.MunicipalityRowDto;

import java.util.List;

/**
 * Consultas de leitura dos distritos e concelhos.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public interface DistrictCustomRepository {

	List<MunicipalityRowDto> findMunicipalities();

	boolean existsMunicipality(String district, String municipality);

}

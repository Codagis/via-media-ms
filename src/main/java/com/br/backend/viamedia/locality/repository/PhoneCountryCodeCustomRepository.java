package com.br.backend.viamedia.locality.repository;

import com.br.backend.viamedia.locality.dto.PhoneCodeDto;

import java.util.List;

/**
 * Consultas de leitura dos indicativos de telefone.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public interface PhoneCountryCodeCustomRepository {

	List<PhoneCodeDto> findOrdered();

}

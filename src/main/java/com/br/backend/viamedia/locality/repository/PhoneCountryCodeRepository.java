package com.br.backend.viamedia.locality.repository;

import com.br.backend.viamedia.locality.entity.PhoneCountryCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos indicativos de telefone. As consultas de leitura estão em
 * {@link PhoneCountryCodeCustomRepository}, implementadas com SQL nativo em {@link PhoneCountryCodeRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public interface PhoneCountryCodeRepository extends JpaRepository<PhoneCountryCode, UUID>, PhoneCountryCodeCustomRepository {
}

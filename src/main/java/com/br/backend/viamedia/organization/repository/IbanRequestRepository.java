package com.br.backend.viamedia.organization.repository;

import com.br.backend.viamedia.organization.entity.IbanRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos pedidos de IBAN. As consultas de leitura estão em {@link IbanRequestCustomRepository},
 * implementadas com SQL nativo em {@link IbanRequestRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface IbanRequestRepository extends JpaRepository<IbanRequest, UUID>, IbanRequestCustomRepository {
}

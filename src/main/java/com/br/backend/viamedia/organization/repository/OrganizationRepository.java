package com.br.backend.viamedia.organization.repository;

import com.br.backend.viamedia.organization.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório das contas (organizações). A escrita usa a entidade {@link Organization}; as consultas de
 * leitura estão em {@link OrganizationCustomRepository}, implementadas com SQL nativo em
 * {@link OrganizationRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public interface OrganizationRepository extends JpaRepository<Organization, UUID>, OrganizationCustomRepository {

}

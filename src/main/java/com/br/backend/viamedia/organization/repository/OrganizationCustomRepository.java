package com.br.backend.viamedia.organization.repository;

import com.br.backend.viamedia.organization.dto.AccountRequirementRowDto;
import com.br.backend.viamedia.organization.dto.AgencyInstallerDto;
import com.br.backend.viamedia.organization.dto.CompanyDto;
import com.br.backend.viamedia.organization.dto.InstallerLookupDto;
import com.br.backend.viamedia.organization.dto.OrganizationSummaryDto;
import com.br.backend.viamedia.organization.enums.OrganizationType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura das contas, devolvidas diretamente como DTOs.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public interface OrganizationCustomRepository {

	Optional<OrganizationSummaryDto> findSummary(UUID organizationId);

	Optional<CompanyDto> findCompany(UUID organizationId);

	Optional<UUID> findPlatformId();

	boolean existsTaxNumber(OrganizationType type, String taxNumber);

	boolean existsCompanyEmail(String email);

	List<AccountRequirementRowDto> findPendingRequirements(UUID organizationId);

	List<AgencyInstallerDto> findAgencyInstallers(UUID agencyOrgId);

	Optional<InstallerLookupDto> findInstallerByTaxNumber(UUID agencyOrgId, String taxNumber);

}

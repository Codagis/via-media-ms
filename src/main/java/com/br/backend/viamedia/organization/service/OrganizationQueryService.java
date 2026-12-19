package com.br.backend.viamedia.organization.service;

import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.organization.dto.AgencyInstallerDto;
import com.br.backend.viamedia.organization.dto.InstallerLookupDto;
import com.br.backend.viamedia.organization.dto.OrganizationSummaryDto;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura sobre contas (organizações), incluindo as empresas instaladoras ligadas a uma empresa de
 * publicidade e a pesquisa de um instalador pelo NIF (T-02.06).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrganizationQueryService {

	private final OrganizationRepository organizations;

	public OrganizationSummaryDto summary(UUID id) {
		return organizations.findSummary(id).orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
	}

	public List<AgencyInstallerDto> agencyInstallers(UUID agencyOrgId) {
		return organizations.findAgencyInstallers(agencyOrgId);
	}

	public Optional<InstallerLookupDto> installer(UUID agencyOrgId, TaxNumber taxNumber) {
		return organizations.findInstallerByTaxNumber(agencyOrgId, taxNumber.value());
	}

	public Optional<UUID> planId(UUID organizationId) {
		return organizations.findById(organizationId).map(organization -> organization.getPlanId());
	}

}

package com.br.backend.viamedia.organization.service;

import com.br.backend.viamedia.commons.dto.PageResponse;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.organization.dto.AgencyClientDto;
import com.br.backend.viamedia.organization.dto.AgencyClientFilter;
import com.br.backend.viamedia.organization.dto.AgencyInstallerDto;
import com.br.backend.viamedia.organization.dto.InstallerLookupDto;
import com.br.backend.viamedia.organization.dto.OrganizationSummaryDto;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura sobre contas (organizações), incluindo as marcas clientes de uma empresa de publicidade
 * (T-02.05): só as da própria agência, e uma marca de outra agência responde como não encontrada. Inclui também as
 * empresas instaladoras ligadas a uma empresa de publicidade e a pesquisa de um instalador pelo NIF (T-02.06).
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

	public PageResponse<AgencyClientDto> agencyClients(UUID agencyOrgId, AgencyClientFilter filter, Pageable pageable) {
		return PageResponse.of(organizations.findAgencyClients(agencyOrgId, filter, pageable));
	}

	public AgencyClientDto agencyClient(UUID agencyOrgId, UUID clientId) {
		return organizations.findAgencyClient(agencyOrgId, clientId).orElseThrow(() -> new ResourceNotFoundException("Esta marca não é cliente da sua empresa."));
	}

	public boolean isClientTaxNumberTaken(UUID agencyOrgId, TaxNumber taxNumber) {
		return organizations.existsAgencyClientTaxNumber(agencyOrgId, taxNumber.value());
	}

	public boolean acceptsClients(UUID organizationId) {
		return organizations.findById(organizationId)
				.filter(organization -> organization.getType() == OrganizationType.AGENCY)
				.filter(organization -> !organization.isDirectBrand())
				.isPresent();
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

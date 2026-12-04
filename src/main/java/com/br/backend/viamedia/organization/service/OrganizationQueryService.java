package com.br.backend.viamedia.organization.service;

import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.organization.dto.OrganizationSummaryDto;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Consultas de leitura sobre contas (organizações).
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

}

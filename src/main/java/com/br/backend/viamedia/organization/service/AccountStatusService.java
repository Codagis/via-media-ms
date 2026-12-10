package com.br.backend.viamedia.organization.service;

import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.organization.dto.AccountRequirementDto;
import com.br.backend.viamedia.organization.dto.AccountResubmittedEvent;
import com.br.backend.viamedia.organization.dto.AccountStatusDto;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.AccountApproval;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Estado da validação da conta da pessoa autenticada (T-00.05): a decisão da Via Media, o motivo da recusa e o que
 * ainda falta enviar (IBAN e comprovativo, documentos da empresa ou do motorista, certificado de matrícula de cada
 * veículo). Uma conta recusada corrige os dados e pede nova análise: volta a pendente e as Operações são avisadas
 * ({@link AccountResubmittedEvent}, RNF-09).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class AccountStatusService {

	private final OrganizationRepository organizations;

	private final ApplicationEventPublisher events;

	@Transactional(readOnly = true)
	public AccountStatusDto status(UUID organizationId) {
		Organization organization = find(organizationId);
		return describe(organization);
	}

	@Transactional
	public AccountStatusDto resubmit(UUID organizationId, UUID userId) {
		Organization organization = find(organizationId);
		organization.resubmit();
		organizations.saveAndFlush(organization);
		events.publishEvent(new AccountResubmittedEvent(organization.getId(), organization.getType(), organization.getName(), userId));
		return describe(organization);
	}

	private AccountStatusDto describe(Organization organization) {
		AccountApproval approval = organization.getReview().status();
		String rejectionNote = Optional.of(approval)
				.filter(AccountApproval.REJECTED::equals)
				.map(rejected -> organization.getReview().note())
				.orElse(null);
		List<AccountRequirementDto> pending = organizations.findPendingRequirements(organization.getId()).stream().map(AccountRequirementDto::of).toList();
		return new AccountStatusDto(approval, rejectionNote, pending);
	}

	private Organization find(UUID organizationId) {
		return organizations.findById(organizationId).orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
	}

}

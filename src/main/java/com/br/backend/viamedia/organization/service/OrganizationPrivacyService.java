package com.br.backend.viamedia.organization.service;

import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Dados pessoais guardados na conta da organização. No motorista independente, a conta é a própria pessoa: quando a
 * pessoa encerra a conta, o nome, o e-mail e o gerente da organização são anonimizados (o NIF e o IBAN ficam).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class OrganizationPrivacyService {

	private final OrganizationRepository organizations;

	@Transactional(propagation = Propagation.MANDATORY)
	public void anonymizeIndependent(UUID organizationId, String name, EmailAddress email) {
		Organization organization = organizations.findById(organizationId).orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
		organization.anonymize(name, email);
		organizations.saveAndFlush(organization);
	}

}

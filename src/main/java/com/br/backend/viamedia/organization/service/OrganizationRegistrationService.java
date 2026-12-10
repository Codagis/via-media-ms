package com.br.backend.viamedia.organization.service;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.organization.dto.CompanyRegistration;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.ServicePackage;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Registo de contas de empresa: diz se um NIF ou um e-mail já estão em uso e cria a conta por validar
 * ({@code PENDING}), com a morada, o responsável e, nas empresas de publicidade, o plano escolhido (com
 * pagamentos pela Via Media, como nas contas criadas pela administração). As contas criadas pela Via Media por
 * convite nascem já aprovadas ({@code APPROVED}) e, nos instaladores, ligadas à empresa de publicidade que os
 * convidou. O registo corre sempre dentro da transação de quem o pede, para a conta e a primeira pessoa ficarem
 * gravadas juntas. Diz também qual é a conta da própria Via Media, onde entra a equipa interna.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Service
@RequiredArgsConstructor
public class OrganizationRegistrationService {

	private static final ServicePackage SIGNUP_PACKAGE = ServicePackage.WITH_PAYMENTS;

	private final OrganizationRepository organizations;

	@Transactional(readOnly = true)
	public boolean isTaxNumberTaken(OrganizationType type, TaxNumber taxNumber) {
		return organizations.existsTaxNumber(type, taxNumber.value());
	}

	@Transactional(readOnly = true)
	public boolean isEmailTaken(EmailAddress email) {
		return organizations.existsCompanyEmail(email.value());
	}

	@Transactional(readOnly = true)
	public UUID platformId() {
		return organizations.findPlatformId().orElseThrow(() -> new IllegalStateException("A conta da Via Media não existe."));
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public UUID registerInvitedCompany(CompanyRegistration registration, UUID reviewer, Optional<UUID> servedAgencyId) {
		Organization organization = Organization.register(registration.type(), registration.name(), registration.taxNumber(), registration.email());
		organization.changeContacts(registration.email(), registration.address(), registration.manager());
		if (registration.directBrand()) {
			organization.markAsDirectBrand();
		}
		servedAgencyId.ifPresent(organization::serveAgency);
		organization.approve(reviewer);
		return organizations.saveAndFlush(organization).getId();
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public UUID registerCompany(CompanyRegistration registration) {
		Organization organization = Organization.register(registration.type(), registration.name(), registration.taxNumber(), registration.email());
		organization.changeContacts(registration.email(), registration.address(), registration.manager());
		registration.planId().ifPresent(planId -> organization.subscribe(planId, SIGNUP_PACKAGE, false));
		if (registration.directBrand()) {
			organization.markAsDirectBrand();
		}
		return organizations.saveAndFlush(organization).getId();
	}

}

package com.br.backend.viamedia.organization.service;

import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.ContactPerson;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.organization.dto.ClientBrandData;
import com.br.backend.viamedia.organization.dto.CompanyRegistration;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.enums.PaymentModel;
import com.br.backend.viamedia.organization.enums.ServicePackage;
import com.br.backend.viamedia.organization.enums.VatRegime;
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
 * gravadas juntas. Diz também qual é a conta da própria Via Media, onde entra a equipa interna. O motorista
 * independente é a sua própria conta ({@code INDEPENDENT}, por validar), com o regime de IVA e os pagamentos diretos.
 * As marcas clientes de uma empresa de publicidade (T-02.05) nascem por validar e só essa agência as altera.
 * Liga e desliga uma empresa instaladora que já existe a uma empresa de publicidade (T-02.06).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Service
@RequiredArgsConstructor
public class OrganizationRegistrationService {

	private static final ServicePackage SIGNUP_PACKAGE = ServicePackage.WITH_PAYMENTS;

	private static final PaymentModel INDEPENDENT_PAYMENTS = PaymentModel.DIRECT;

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

	@Transactional(propagation = Propagation.MANDATORY)
	public UUID registerIndependent(ContactPerson driver, TaxNumber taxNumber, VatRegime vatRegime) {
		Organization organization = Organization.register(OrganizationType.INDEPENDENT, driver.name(), taxNumber, driver.email());
		organization.changeContacts(driver.email(), null, driver);
		organization.configurePayouts(INDEPENDENT_PAYMENTS, vatRegime, false);
		return organizations.saveAndFlush(organization).getId();
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public UUID registerClientBrand(UUID agencyOrgId, ClientBrandData client) {
		Organization brand = Organization.registerAdvertiser(agencyOrgId, client.name(), client.taxNumber(), client.email());
		brand.changeContacts(client.email(), client.address(), client.manager());
		return organizations.saveAndFlush(brand).getId();
	}

	@Transactional
	public void changeClientBrand(UUID agencyOrgId, UUID clientId, ClientBrandData client) {
		Organization brand = organizations.findById(clientId)
				.filter(found -> found.isClientOf(agencyOrgId))
				.orElseThrow(() -> new ResourceNotFoundException("Esta marca não é cliente da sua empresa."));
		brand.rename(client.name());
		brand.changeContacts(client.email(), client.address(), client.manager());
		organizations.saveAndFlush(brand);
	}

	@Transactional
	public void linkInstaller(UUID installerOrgId, UUID agencyOrgId) {
		Organization installer = organizations.findById(installerOrgId).orElseThrow(OrganizationRegistrationService::installerNotFound);
		installer.serveAgency(agencyOrgId);
		organizations.saveAndFlush(installer);
	}

	@Transactional
	public void unlinkInstaller(UUID installerOrgId, UUID agencyOrgId) {
		Organization installer = organizations.findById(installerOrgId)
				.filter(found -> found.servedAgencies().contains(agencyOrgId))
				.orElseThrow(OrganizationRegistrationService::installerNotFound);
		installer.stopServingAgency(agencyOrgId);
		organizations.saveAndFlush(installer);
	}

	private static ResourceNotFoundException installerNotFound() {
		return new ResourceNotFoundException("Este instalador não trabalha com a sua empresa.");
	}

}

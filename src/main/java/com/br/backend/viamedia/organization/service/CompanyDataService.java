package com.br.backend.viamedia.organization.service;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.ContactPerson;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.PhoneNumber;
import com.br.backend.viamedia.commons.vo.PostalAddress;
import com.br.backend.viamedia.organization.dto.CompanyDataRequest;
import com.br.backend.viamedia.organization.dto.CompanyDto;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.repository.IbanRequestRepository;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Dados da empresa da pessoa autenticada (T-01.05): mostra a identificação, a morada, o responsável, o IBAN validado e
 * o pedido de IBAN mais recente, e altera os dados do cadastro. O NIF não muda por aqui (dado fiscal, só com nova
 * validação) e o e-mail da empresa continua único na plataforma.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
@Service
@RequiredArgsConstructor
public class CompanyDataService {

	private static final String EMAIL_FIELD = "email";

	private static final String MANAGER_EMAIL_FIELD = "managerEmail";

	private static final String MANAGER_PHONE_FIELD = "managerPhone";

	private static final String POSTAL_CODE_FIELD = "postalCode";

	private final OrganizationRepository organizations;

	private final IbanRequestRepository ibanRequests;

	@Transactional(readOnly = true)
	public CompanyDto company(UUID organizationId) {
		CompanyDto company = organizations.findCompany(organizationId).orElseThrow(CompanyDataService::notFound);
		company.setIbanRequest(ibanRequests.findLatest(organizationId).orElse(null));
		return company;
	}

	@Transactional
	public CompanyDto update(UUID organizationId, CompanyDataRequest request) {
		Organization organization = organizations.findById(organizationId).orElseThrow(CompanyDataService::notFound);
		Map<String, String> problems = new LinkedHashMap<>();
		Optional<EmailAddress> email = parsed(() -> EmailAddress.of(request.email()));
		report(problems, EMAIL_FIELD, email.isEmpty(), "E-mail inválido.");
		report(problems, EMAIL_FIELD, email.filter(changed -> !changed.equals(organization.getEmail())).filter(this::isEmailTaken).isPresent(),
				"Já existe uma conta com este e-mail.");
		Optional<EmailAddress> managerEmail = parsed(() -> EmailAddress.of(request.managerEmail()));
		report(problems, MANAGER_EMAIL_FIELD, managerEmail.isEmpty(), "E-mail inválido.");
		Optional<PhoneNumber> phone = parsed(() -> PhoneNumber.of(request.managerPhone()));
		report(problems, MANAGER_PHONE_FIELD, phone.isEmpty(), "Telefone inválido.");
		Optional<PostalAddress> address = parsed(() -> new PostalAddress(request.address().strip(), request.postalCode(), request.district().strip(),
				request.municipality().strip()));
		report(problems, POSTAL_CODE_FIELD, address.isEmpty(), "Morada inválida: confira o código postal, o distrito e o concelho.");
		if (!problems.isEmpty()) {
			throw new InvalidFieldsException(problems);
		}
		organization.rename(request.name().strip());
		organization.changeContacts(email.orElseThrow(), address.orElseThrow(),
				new ContactPerson(request.managerName().strip(), managerEmail.orElseThrow(), phone.orElseThrow()));
		organizations.saveAndFlush(organization);
		return company(organizationId);
	}

	private boolean isEmailTaken(EmailAddress email) {
		return organizations.existsCompanyEmail(email.value());
	}

	private static ResourceNotFoundException notFound() {
		return new ResourceNotFoundException("Conta não encontrada.");
	}

	private static void report(Map<String, String> problems, String field, boolean failed, String message) {
		if (failed) {
			problems.putIfAbsent(field, message);
		}
	}

	private static <T> Optional<T> parsed(Supplier<T> parser) {
		try {
			return Optional.of(parser.get());
		}
		catch (DomainRuleViolationException exception) {
			return Optional.empty();
		}
	}

}

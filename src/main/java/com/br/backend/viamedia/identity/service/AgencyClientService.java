package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.dto.PageResponse;
import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.ContactPerson;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.PhoneNumber;
import com.br.backend.viamedia.commons.vo.PostalAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.dto.AgencyClientRequest;
import com.br.backend.viamedia.identity.dto.ClientBrandRegisteredEvent;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.organization.dto.AgencyClientDto;
import com.br.backend.viamedia.organization.dto.AgencyClientFilter;
import com.br.backend.viamedia.organization.dto.ClientBrandData;
import com.br.backend.viamedia.organization.service.OrganizationQueryService;
import com.br.backend.viamedia.organization.service.OrganizationRegistrationService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Marcas clientes da empresa de publicidade (T-02.05, US-06.01). A agência vem sempre da sessão.
 * <ul>
 * <li>Lista as marcas da agência, com o estado da validação, pesquisa e paginação; uma marca de outra agência responde
 * como não encontrada.</li>
 * <li>Regista a marca por validar ({@code PENDING}): a agência já pode criar campanhas para ela e a marca entra na fila
 * de validação da Via Media (T-08.02). O NIF é único dentro da agência e o e-mail é o acesso do utilizador da marca
 * ({@code ADVERTISER_USER}), criado no Keycloak sem senha; recebe o e-mail de ativação. Se a gravação falhar, a
 * identidade é apagada. Publica {@link ClientBrandRegisteredEvent} para os avisos à Operações Via Media (RNF-09).</li>
 * <li>Corrige o nome, a morada e o contacto. O NIF (dado fiscal) e o e-mail (o acesso do utilizador da marca) não
 * mudam por aqui.</li>
 * </ul>
 * Uma marca com contrato direto não tem clientes.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@Service
@RequiredArgsConstructor
public class AgencyClientService {

	private static final String NIF_FIELD = "nif";

	private static final String EMAIL_FIELD = "email";

	private static final String ADDRESS_FIELD = "address";

	private static final String MANAGER_PHONE_FIELD = "managerPhone";

	private static final String EMAIL_TAKEN = "Já existe uma conta com este e-mail.";

	private final OrganizationQueryService organizationQueries;

	private final OrganizationRegistrationService organizationRegistration;

	private final UserRepository users;

	private final InvitedIdentityService identities;

	private final TransactionTemplate transactions;

	private final ApplicationEventPublisher events;

	public PageResponse<AgencyClientDto> list(AuthenticatedUser principal, AgencyClientFilter filter, Pageable pageable) {
		return organizationQueries.agencyClients(principal.organizationId(), filter, pageable);
	}

	public AgencyClientDto register(AgencyClientRequest request, AuthenticatedUser principal) {
		UUID agencyOrgId = principal.organizationId();
		DomainGuard.require(organizationQueries.acceptsClients(agencyOrgId), "Uma marca com contrato direto não regista clientes.");
		Map<String, String> problems = new LinkedHashMap<>();
		Optional<TaxNumber> taxNumber = parsed(() -> TaxNumber.of(request.nif()));
		report(problems, NIF_FIELD, taxNumber.isEmpty(), "NIF inválido: confira os algarismos.");
		report(problems, NIF_FIELD, taxNumber.filter(nif -> organizationQueries.isClientTaxNumberTaken(agencyOrgId, nif)).isPresent(),
				"Esta marca já é cliente da sua empresa.");
		Optional<EmailAddress> email = parsed(() -> EmailAddress.of(request.email()));
		report(problems, EMAIL_FIELD, email.isEmpty(), "E-mail inválido.");
		report(problems, EMAIL_FIELD, email.filter(address -> users.existsByEmail(address.value())).isPresent(), EMAIL_TAKEN);
		ClientBrandData client = validated(request, taxNumber, email, problems);
		String subject = createIdentity(client.manager().name(), client.email());
		UUID clientId = persist(agencyOrgId, client, subject);
		identities.sendActivation(subject);
		events.publishEvent(new ClientBrandRegisteredEvent(clientId, agencyOrgId, client.name(), principal.id()));
		return organizationQueries.agencyClient(agencyOrgId, clientId);
	}

	public AgencyClientDto update(UUID clientId, AgencyClientRequest request, AuthenticatedUser principal) {
		UUID agencyOrgId = principal.organizationId();
		AgencyClientDto current = organizationQueries.agencyClient(agencyOrgId, clientId);
		Map<String, String> problems = new LinkedHashMap<>();
		Optional<TaxNumber> taxNumber = parsed(() -> TaxNumber.of(request.nif()));
		report(problems, NIF_FIELD, taxNumber.filter(nif -> nif.value().equals(current.getNif())).isEmpty(),
				"O NIF da marca não se altera. Registe outra marca se o NIF estiver errado.");
		Optional<EmailAddress> email = parsed(() -> EmailAddress.of(request.email()));
		report(problems, EMAIL_FIELD, email.filter(address -> address.value().equals(current.getEmail())).isEmpty(),
				"O e-mail da marca não se altera: é o acesso do utilizador da marca.");
		organizationRegistration.changeClientBrand(agencyOrgId, clientId, validated(request, taxNumber, email, problems));
		return organizationQueries.agencyClient(agencyOrgId, clientId);
	}

	private static ClientBrandData validated(AgencyClientRequest request, Optional<TaxNumber> taxNumber, Optional<EmailAddress> email,
			Map<String, String> problems) {
		Optional<String> phoneText = present(request.managerPhone());
		Optional<PhoneNumber> phone = phoneText.flatMap(text -> parsed(() -> PhoneNumber.of(text)));
		report(problems, MANAGER_PHONE_FIELD, phoneText.isPresent() && phone.isEmpty(), "Telefone inválido.");
		boolean addressGiven = Stream.of(request.address(), request.postalCode(), request.district(), request.municipality()).anyMatch(text -> present(text).isPresent());
		Optional<PostalAddress> address = Optional.of(addressGiven).filter(Boolean::booleanValue)
				.flatMap(given -> parsed(() -> new PostalAddress(strip(request.address()), request.postalCode(), strip(request.district()), strip(request.municipality()))));
		report(problems, ADDRESS_FIELD, addressGiven && address.isEmpty(), "Indique a morada completa: rua, código postal, distrito e concelho.");
		if (!problems.isEmpty()) {
			throw new InvalidFieldsException(problems);
		}
		String name = request.name().strip();
		String contactName = present(request.managerName()).orElse(name);
		ContactPerson manager = new ContactPerson(contactName, email.orElseThrow(), phone.orElse(null));
		return new ClientBrandData(name, taxNumber.orElseThrow(), email.orElseThrow(), address.orElse(null), manager);
	}

	private String createIdentity(String name, EmailAddress email) {
		try {
			return identities.create(name, email);
		}
		catch (ResourceConflictException exception) {
			throw new InvalidFieldsException(Map.of(EMAIL_FIELD, EMAIL_TAKEN));
		}
	}

	private UUID persist(UUID agencyOrgId, ClientBrandData client, String subject) {
		try {
			return transactions.execute(status -> {
				UUID clientId = organizationRegistration.registerClientBrand(agencyOrgId, client);
				User brandUser = new User(clientId, client.manager().name(), client.email(), Set.of(UserRole.ADVERTISER_USER));
				brandUser.linkIdentity(subject);
				users.saveAndFlush(brandUser);
				return clientId;
			});
		}
		catch (DataIntegrityViolationException exception) {
			identities.discard(subject);
			throw new ResourceConflictException("Esta marca já foi registada. Confira o NIF e o e-mail.");
		}
		catch (RuntimeException exception) {
			identities.discard(subject);
			throw exception;
		}
	}

	private static Optional<String> present(String text) {
		return Optional.ofNullable(text).map(String::strip).filter(stripped -> !stripped.isEmpty());
	}

	private static String strip(String text) {
		return present(text).orElse(null);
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

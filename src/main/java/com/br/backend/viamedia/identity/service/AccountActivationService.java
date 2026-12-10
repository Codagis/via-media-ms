package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.LinkUnavailableException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.ContactPerson;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.PhoneNumber;
import com.br.backend.viamedia.commons.vo.PostalAddress;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import com.br.backend.viamedia.identity.dto.AccountActivatedEvent;
import com.br.backend.viamedia.identity.dto.AccountActivationRequest;
import com.br.backend.viamedia.identity.dto.AccountInviteDto;
import com.br.backend.viamedia.identity.dto.ActivationDto;
import com.br.backend.viamedia.identity.entity.AccountInvite;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.AccountInviteKind;
import com.br.backend.viamedia.identity.enums.AccountInviteStatus;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.repository.AccountInviteRepository;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.organization.dto.CompanyRegistration;
import com.br.backend.viamedia.organization.enums.AccountApproval;
import com.br.backend.viamedia.organization.service.OrganizationQueryService;
import com.br.backend.viamedia.organization.service.OrganizationRegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Ativação de uma conta criada por convite (T-00.04, US-02.03): empresas fechadas pelo comercial da Via Media, a
 * equipa interna e os instaladores cadastrados por uma empresa de publicidade.
 * <ol>
 * <li>Abre o link: tem de existir, não ter expirado, não ter sido usado nem cancelado.</li>
 * <li>Confere os dados: telefone e, nas contas de empresa, o e-mail e a morada da empresa. O NIF e o e-mail da
 * pessoa vêm do convite e não podem já estar em uso.</li>
 * <li>Cria a identidade no Keycloak, sem senha.</li>
 * <li>Numa só transação cria a conta da empresa já aprovada ({@code APPROVED}; o IBAN e os documentos continuam a
 * passar pela validação) ou, na equipa, liga a pessoa à conta da Via Media com os acessos do convite; grava a
 * pessoa e dá o convite como aceite. Se a gravação falhar, a identidade é apagada.</li>
 * <li>Envia o e-mail para confirmar o e-mail e definir a senha e publica {@link AccountActivatedEvent}, para avisar
 * quem criou o convite (RNF-09).</li>
 * </ol>
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Service
@RequiredArgsConstructor
public class AccountActivationService {

	private static final String NOT_FOUND = "Este link de ativação não existe. Confira o endereço ou peça um novo a quem o enviou.";

	private static final String EMAIL_TAKEN = "Já existe uma conta com este e-mail. Entre com ela.";

	private static final String NAME_FIELD = "name";

	private static final String PHONE_FIELD = "phone";

	private static final Pattern POSTAL_CODE_FORMAT = Pattern.compile("^[0-9]{4}-[0-9]{3}$");

	private static final String COMPANY_EMAIL_FIELD = "companyEmail";

	private static final String ADDRESS_FIELD = "address";

	private static final String POSTAL_CODE_FIELD = "postalCode";

	private static final String DISTRICT_FIELD = "district";

	private static final String MUNICIPALITY_FIELD = "municipality";

	private final AccountInviteRepository invites;

	private final UserRepository users;

	private final OrganizationRegistrationService registrations;

	private final OrganizationQueryService organizations;

	private final InvitedIdentityService identities;

	private final TransactionTemplate transactions;

	private final ApplicationEventPublisher events;

	public AccountInviteDto open(String token) {
		AccountInvite invite = usable(token);
		String invitedBy = Optional.ofNullable(invite.getAgencyOrgId()).map(agency -> organizations.summary(agency).getName()).orElse(null);
		return new AccountInviteDto(invite.getKind(), invite.roles(), invite.getCompanyName(), invite.getName(), invite.getEmail().value(),
				Optional.ofNullable(invite.getPhone()).map(PhoneNumber::value).orElse(null), invitedBy);
	}

	public ActivationDto activate(String token, AccountActivationRequest request) {
		AccountInvite invite = usable(token);
		Activation activation = validated(invite, request);
		String subject = createIdentity(activation.holder());
		Activated activated = persist(invite.getId(), activation, subject);
		identities.sendActivation(subject);
		events.publishEvent(new AccountActivatedEvent(invite.getId(), invite.getKind(), invite.getCreatedBy(), activated.organizationId(), activated.userId(),
				activation.holder().name()));
		return new ActivationDto(activated.organizationId(), AccountApproval.APPROVED, activation.holder().email().value());
	}

	private AccountInvite usable(String token) {
		AccountInvite invite = Optional.ofNullable(token).filter(value -> !value.isBlank())
				.flatMap(value -> invites.findIdByTokenHash(Sha256Digest.digestOf(value).value()))
				.flatMap(invites::findById)
				.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		ensureUsable(invite);
		return invite;
	}

	private static void ensureUsable(AccountInvite invite) {
		if (invite.getStatus() == AccountInviteStatus.ACCEPTED) {
			throw new LinkUnavailableException("invitation_used", "Esta conta já foi ativada. Entre com ela.");
		}
		if (invite.getStatus() == AccountInviteStatus.CANCELLED) {
			throw new LinkUnavailableException("invitation_cancelled", "Este convite foi cancelado. Fale com quem o enviou.");
		}
		if (invite.getStatus() == AccountInviteStatus.EXPIRED || invite.isExpired()) {
			throw new LinkUnavailableException("invitation_expired", "Este link expirou. Peça um novo a quem o enviou.");
		}
	}

	private Activation validated(AccountInvite invite, AccountActivationRequest request) {
		AccountInviteKind kind = invite.getKind();
		boolean company = kind.isCompanyAccount();
		if (users.existsByEmail(invite.getEmail().value())) {
			throw new ResourceConflictException(EMAIL_TAKEN);
		}
		if (company && registrations.isTaxNumberTaken(kind.getOrganizationType(), invite.getTaxNumber())) {
			throw new ResourceConflictException("Já existe uma empresa com este NIF. Fale com a Via Media.");
		}
		Map<String, String> problems = new LinkedHashMap<>();
		report(problems, NAME_FIELD, isBlank(request.name()), "Indique o seu nome.");
		Optional<PhoneNumber> phone = parsed(() -> PhoneNumber.of(request.phone()));
		report(problems, PHONE_FIELD, isBlank(request.phone()), "Indique o telefone.");
		report(problems, PHONE_FIELD, phone.isEmpty(), "Telefone inválido.");
		Optional<EmailAddress> companyEmail = parsed(() -> EmailAddress.of(request.companyEmail()));
		report(problems, COMPANY_EMAIL_FIELD, company && companyEmail.isEmpty(), "Indique um e-mail válido da empresa.");
		report(problems, COMPANY_EMAIL_FIELD, company && companyEmail.filter(registrations::isEmailTaken).isPresent(), "Já existe uma conta com este e-mail.");
		report(problems, ADDRESS_FIELD, company && isBlank(request.address()), "Indique a morada.");
		report(problems, POSTAL_CODE_FIELD, company && isBlank(request.postalCode()), "Indique o código postal.");
		report(problems, POSTAL_CODE_FIELD, company && !POSTAL_CODE_FORMAT.matcher(String.valueOf(request.postalCode())).matches(), "Use o formato 1234-567.");
		report(problems, DISTRICT_FIELD, company && isBlank(request.district()), "Indique o distrito.");
		report(problems, MUNICIPALITY_FIELD, company && isBlank(request.municipality()), "Indique o concelho.");
		if (!problems.isEmpty()) {
			throw new InvalidFieldsException(problems);
		}
		ContactPerson holder = new ContactPerson(request.name().strip(), invite.getEmail(), phone.orElseThrow());
		Optional<CompanyRegistration> registration = Optional.of(kind).filter(AccountInviteKind::isCompanyAccount)
				.map(companyKind -> new CompanyRegistration(companyKind.getOrganizationType(), invite.getCompanyName(), invite.getTaxNumber(),
						companyEmail.orElseThrow(), new PostalAddress(request.address().strip(), request.postalCode(), request.district().strip(),
								request.municipality().strip()), holder, companyKind.isDirectBrand(), Optional.empty()));
		return new Activation(holder, registration);
	}

	private String createIdentity(ContactPerson holder) {
		try {
			return identities.create(holder.name(), holder.email());
		}
		catch (ResourceConflictException exception) {
			throw new ResourceConflictException(EMAIL_TAKEN);
		}
	}

	private Activated persist(UUID inviteId, Activation activation, String subject) {
		try {
			return transactions.execute(status -> {
				AccountInvite invite = invites.findById(inviteId).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
				ensureUsable(invite);
				UUID organizationId = activation.company()
						.map(company -> registrations.registerInvitedCompany(company, invite.getCreatedBy(), Optional.ofNullable(invite.getAgencyOrgId())))
						.orElseGet(registrations::platformId);
				User user = new User(organizationId, activation.holder().name(), activation.holder().email(), rolesOf(invite));
				user.changeProfile(activation.holder().name(), activation.holder().phone(), null);
				user.linkIdentity(subject);
				Optional.ofNullable(invite.getTeamRoleId()).ifPresent(teamRole -> user.joinTeam(teamRole, invite.getPermissions()));
				UUID userId = users.saveAndFlush(user).getId();
				invite.accept(userId);
				invites.saveAndFlush(invite);
				return new Activated(organizationId, userId);
			});
		}
		catch (OptimisticLockingFailureException exception) {
			identities.discard(subject);
			throw new LinkUnavailableException("invitation_used", "Esta conta já foi ativada. Entre com ela.");
		}
		catch (DataIntegrityViolationException exception) {
			identities.discard(subject);
			throw new ResourceConflictException("Já existe uma conta com estes dados. Fale com a Via Media.");
		}
		catch (RuntimeException exception) {
			identities.discard(subject);
			throw exception;
		}
	}

	private static Set<UserRole> rolesOf(AccountInvite invite) {
		return Optional.ofNullable(invite.getKind().getHolderRole()).map(Set::of).orElseGet(invite::roles);
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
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

	private record Activation(ContactPerson holder, Optional<CompanyRegistration> company) {
	}

	private record Activated(UUID organizationId, UUID userId) {
	}

}

package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.LinkUnavailableException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.commons.vo.PhoneNumber;
import com.br.backend.viamedia.fleet.dto.OpenFleetInvitation;
import com.br.backend.viamedia.fleet.service.FleetInvitationService;
import com.br.backend.viamedia.identity.dto.ActivationDto;
import com.br.backend.viamedia.identity.dto.FleetDriverActivationRequest;
import com.br.backend.viamedia.identity.dto.FleetDriverJoinedEvent;
import com.br.backend.viamedia.identity.dto.FleetInvitationDto;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.identity.vo.OwnCarPayout;
import com.br.backend.viamedia.organization.service.OrganizationQueryService;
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

/**
 * Registo do motorista pelo link de convite da frota (T-00.04, US-03.02).
 * <ol>
 * <li>Abre o link: tem de existir, não ter expirado e não ter sido usado (cada link serve uma pessoa).</li>
 * <li>Confere os dados: e-mail livre, telefone e, com carro próprio, o IBAN. Os erros vêm por campo.</li>
 * <li>Cria a identidade no Keycloak, sem senha.</li>
 * <li>Numa só transação grava o motorista como {@code FLEET_DRIVER} da frota (com carro próprio, o IBAN fica por
 * validar pela frota) e dá o link como usado. Se a gravação falhar, a identidade é apagada.</li>
 * <li>Envia o e-mail para confirmar o e-mail e definir a senha e publica {@link FleetDriverJoinedEvent}, para
 * avisar os gestores da frota (RNF-09).</li>
 * </ol>
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Service
@RequiredArgsConstructor
public class FleetDriverInvitationService {

	private static final String NAME_FIELD = "name";

	private static final String EMAIL_FIELD = "email";

	private static final String PHONE_FIELD = "phone";

	private static final String IBAN_FIELD = "iban";

	private static final String EMAIL_TAKEN = "Já existe uma pessoa com este e-mail. Entre com ela ou recupere a senha.";

	private final FleetInvitationService invitations;

	private final OrganizationQueryService organizations;

	private final UserRepository users;

	private final InvitedIdentityService identities;

	private final TransactionTemplate transactions;

	private final ApplicationEventPublisher events;

	public FleetInvitationDto open(String token) {
		OpenFleetInvitation invitation = invitations.open(token);
		return new FleetInvitationDto(organizations.summary(invitation.fleetOrgId()).getName(), invitation.contactEmail());
	}

	public ActivationDto accept(String token, FleetDriverActivationRequest request) {
		OpenFleetInvitation invitation = invitations.open(token);
		Driver driver = validated(request);
		String subject = createIdentity(request.name().strip(), driver.email());
		UUID driverId = persist(invitation, request.name().strip(), driver, subject);
		identities.sendActivation(subject);
		events.publishEvent(new FleetDriverJoinedEvent(invitation.fleetOrgId(), driverId, request.name().strip(), driver.iban().isPresent()));
		return new ActivationDto(invitation.fleetOrgId(), organizations.summary(invitation.fleetOrgId()).getApproval(), driver.email().value());
	}

	private Driver validated(FleetDriverActivationRequest request) {
		Map<String, String> problems = new LinkedHashMap<>();
		report(problems, NAME_FIELD, isBlank(request.name()), "Indique o seu nome.");
		Optional<EmailAddress> email = parsed(() -> EmailAddress.of(request.email()));
		report(problems, EMAIL_FIELD, isBlank(request.email()), "Indique o seu e-mail.");
		report(problems, EMAIL_FIELD, email.isEmpty(), "E-mail inválido.");
		report(problems, EMAIL_FIELD, email.filter(value -> users.existsByEmail(value.value())).isPresent(), EMAIL_TAKEN);
		Optional<PhoneNumber> phone = parsed(() -> PhoneNumber.of(request.phone()));
		report(problems, PHONE_FIELD, isBlank(request.phone()), "Indique o telefone.");
		report(problems, PHONE_FIELD, phone.isEmpty(), "Telefone inválido.");
		Optional<Iban> iban = Optional.ofNullable(request.iban()).filter(value -> request.ownCar()).flatMap(value -> parsed(() -> Iban.of(value)));
		report(problems, IBAN_FIELD, request.ownCar() && isBlank(request.iban()), "Indique o IBAN onde recebe da frota.");
		report(problems, IBAN_FIELD, request.ownCar() && iban.isEmpty(), "IBAN inválido: confira as letras e os algarismos.");
		if (!problems.isEmpty()) {
			throw new InvalidFieldsException(problems);
		}
		return new Driver(email.orElseThrow(), phone.orElseThrow(), iban);
	}

	private String createIdentity(String name, EmailAddress email) {
		try {
			return identities.create(name, email);
		}
		catch (ResourceConflictException exception) {
			throw new InvalidFieldsException(Map.of(EMAIL_FIELD, EMAIL_TAKEN));
		}
	}

	private UUID persist(OpenFleetInvitation invitation, String name, Driver driver, String subject) {
		try {
			return transactions.execute(status -> {
				User user = new User(invitation.fleetOrgId(), name, driver.email(), Set.of(UserRole.FLEET_DRIVER));
				user.changeProfile(name, driver.phone(), null);
				user.linkIdentity(subject);
				driver.iban().ifPresent(iban -> user.useOwnCar(OwnCarPayout.submit(null, iban, null)));
				UUID driverId = users.saveAndFlush(user).getId();
				invitations.accept(invitation.id(), driverId);
				return driverId;
			});
		}
		catch (OptimisticLockingFailureException exception) {
			identities.discard(subject);
			throw new LinkUnavailableException("invitation_used", "Este link já foi usado. Se já tem conta, entre com ela; senão, peça um novo à frota.");
		}
		catch (DataIntegrityViolationException exception) {
			identities.discard(subject);
			throw new InvalidFieldsException(Map.of(EMAIL_FIELD, EMAIL_TAKEN));
		}
		catch (RuntimeException exception) {
			identities.discard(subject);
			throw exception;
		}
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

	private record Driver(EmailAddress email, PhoneNumber phone, Optional<Iban> iban) {
	}

}

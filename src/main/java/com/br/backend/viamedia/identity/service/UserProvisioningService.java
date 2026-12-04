package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.identity.dto.CreateUserRequest;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.organization.repository.OrganizationRepository;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.security.dto.KeycloakUserRepresentation;
import com.br.backend.viamedia.security.enums.KeycloakRequiredAction;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.security.keycloak.KeycloakIntegrationException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Ciclo de vida das identidades geridas pela administração:
 * <ul>
 * <li>cria a pessoa na Via Media e a identidade no Keycloak (sem palavra-passe: a pessoa recebe um link
 * para confirmar o e-mail e definir a palavra-passe; a equipa da Via Media configura também o TOTP);</li>
 * <li>suspende (desativa no Keycloak e termina as sessões), bloqueia (termina as sessões) e reativa;</li>
 * <li>repõe o segundo fator quando a pessoa perde o dispositivo.</li>
 * </ul>
 * Se a gravação na base de dados falhar depois de criada a identidade, a identidade é apagada.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Service
@RequiredArgsConstructor
public class UserProvisioningService {

	private static final Logger LOGGER = LoggerFactory.getLogger(UserProvisioningService.class);

	private final UserRepository users;

	private final OrganizationRepository organizations;

	private final KeycloakAdminClient keycloak;

	private final TransactionTemplate transactions;

	public UUID create(CreateUserRequest request) {
		return register(request, () -> keycloak.createUser(identity(request)));
	}

	public UUID createAdoptingExistingIdentity(CreateUserRequest request) {
		return register(request, () -> keycloak.findSubjectByEmail(EmailAddress.of(request.email()).value())
				.orElseGet(() -> keycloak.createUser(identity(request))));
	}

	public void suspend(UUID userId, String reason, AuthenticatedUser administrator) {
		String subject = changeStatus(userId, administrator, user -> user.suspend(reason));
		keycloak.setEnabled(subject, false);
		keycloak.logout(subject);
	}

	public void block(UUID userId, String reason, AuthenticatedUser administrator) {
		String subject = changeStatus(userId, administrator, user -> user.block(reason));
		keycloak.logout(subject);
	}

	public void reactivate(UUID userId, AuthenticatedUser administrator) {
		String subject = changeStatus(userId, administrator, User::reactivate);
		keycloak.setEnabled(subject, true);
	}

	public void resetMfa(UUID userId) {
		User user = users.getRequired(userId);
		String subject = requireIdentity(user);
		keycloak.removeOneTimePasswords(subject);
		Optional.of(user).filter(User::requiresMfa).ifPresent(required -> keycloak.requireAction(subject, KeycloakRequiredAction.CONFIGURE_TOTP));
		keycloak.logout(subject);
	}

	public void resendActivation(UUID userId) {
		String subject = requireIdentity(users.getRequired(userId));
		List<KeycloakRequiredAction> pending = keycloak.getUser(subject).pendingActions().stream()
				.filter(action -> List.of(KeycloakRequiredAction.values()).stream().map(Enum::name).anyMatch(action::equals))
				.map(KeycloakRequiredAction::valueOf)
				.toList();
		DomainGuard.require(!pending.isEmpty(), "A pessoa já ativou a conta.");
		keycloak.sendActionsEmail(subject, pending);
	}

	private UUID register(CreateUserRequest request, IdentitySource identitySource) {
		EmailAddress email = EmailAddress.of(request.email());
		requireNewPerson(request.organizationId(), email);
		String subject = identitySource.subject();
		UUID userId = persist(request, email, subject);
		sendActivation(subject, actionsFor(request));
		return userId;
	}

	private UUID persist(CreateUserRequest request, EmailAddress email, String subject) {
		try {
			return transactions.execute(status -> {
				User user = new User(request.organizationId(), request.name(), email, request.roles());
				user.linkIdentity(subject);
				Optional.of(user).filter(User::isPlatformStaff).ifPresent(User::enableMfa);
				return users.save(user).getId();
			});
		}
		catch (RuntimeException exception) {
			discardIdentity(subject);
			throw exception;
		}
	}

	private void requireNewPerson(UUID organizationId, EmailAddress email) {
		if (!organizations.existsById(organizationId)) {
			throw new ResourceNotFoundException("Conta não encontrada.");
		}
		if (users.existsByEmail(email.value())) {
			throw new ResourceConflictException("Já existe uma pessoa com este e-mail.");
		}
	}

	private String changeStatus(UUID userId, AuthenticatedUser administrator, Consumer<User> change) {
		DomainGuard.require(!userId.equals(administrator.id()), "Não pode alterar o estado da sua própria conta.");
		return transactions.execute(status -> {
			User user = users.getRequired(userId);
			change.accept(user);
			return requireIdentity(user);
		});
	}

	private void sendActivation(String subject, List<KeycloakRequiredAction> actions) {
		try {
			keycloak.sendActionsEmail(subject, actions);
		}
		catch (KeycloakIntegrationException exception) {
			LOGGER.warn("A pessoa foi criada mas o e-mail de ativação falhou; pode ser reenviado pela administração.", exception);
		}
	}

	private void discardIdentity(String subject) {
		try {
			keycloak.deleteUser(subject);
		}
		catch (KeycloakIntegrationException exception) {
			LOGGER.error("Identidade órfã no Keycloak após falha ao gravar a pessoa: {}", subject, exception);
		}
	}

	private static KeycloakUserRepresentation identity(CreateUserRequest request) {
		return KeycloakUserRepresentation.newUser(EmailAddress.of(request.email()).value(), request.name(), actionsFor(request));
	}

	private static List<KeycloakRequiredAction> actionsFor(CreateUserRequest request) {
		List<KeycloakRequiredAction> actions = new ArrayList<>(List.of(KeycloakRequiredAction.VERIFY_EMAIL, KeycloakRequiredAction.UPDATE_PASSWORD));
		if (request.roles().stream().anyMatch(UserRole::isPlatformStaff)) {
			actions.add(KeycloakRequiredAction.CONFIGURE_TOTP);
		}
		return List.copyOf(actions);
	}

	private static String requireIdentity(User user) {
		return Optional.ofNullable(user.getExternalSubject())
				.orElseThrow(() -> new ResourceConflictException("A pessoa ainda não tem identidade no Keycloak."));
	}

	@FunctionalInterface
	private interface IdentitySource {

		String subject();

	}

}

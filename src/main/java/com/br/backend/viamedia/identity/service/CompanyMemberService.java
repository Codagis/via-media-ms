package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.identity.dto.CompanyMemberDto;
import com.br.backend.viamedia.identity.dto.CompanyMemberInvitationRequest;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Pessoas da empresa de quem está autenticado (T-01.06, US-02.04). A empresa vem sempre da sessão.
 * <ul>
 * <li>Lista as pessoas da empresa (administradores e utilizadores da agência ou gestores da frota) com o papel e o
 * estado; as contas encerradas não aparecem.</li>
 * <li>Convida: o administrador da agência convida {@code AGENCY_ADMIN} ou {@code AGENCY_USER}; o gestor da frota
 * convida outros gestores. A pessoa fica criada na mesma empresa e recebe do Keycloak o link para confirmar o e-mail e
 * definir a senha; se a gravação falhar, a identidade é apagada.</li>
 * <li>Desativa (suspende, sem acesso): ninguém desativa a si próprio nem o último administrador da empresa.</li>
 * </ul>
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
@Service
@RequiredArgsConstructor
public class CompanyMemberService {

	private static final String DEACTIVATION_REASON = "Desativada pela empresa.";

	private static final String NOT_FOUND = "Esta pessoa não pertence à sua empresa.";

	private static final String EMAIL_TAKEN = "Já existe uma conta com este e-mail.";

	private static final Map<UserRole, Set<UserRole>> INVITABLE_BY_ADMINISTRATOR = Map.of(
			UserRole.AGENCY_ADMIN, Set.of(UserRole.AGENCY_ADMIN, UserRole.AGENCY_USER),
			UserRole.FLEET_MANAGER, Set.of(UserRole.FLEET_MANAGER));

	private static final Set<UserRole> COMPANY_ROLES = INVITABLE_BY_ADMINISTRATOR.values().stream()
			.flatMap(Set::stream).collect(Collectors.toUnmodifiableSet());

	private final UserRepository users;

	private final InvitedIdentityService identities;

	private final UserProvisioningService provisioning;

	private final TransactionTemplate transactions;

	public List<CompanyMemberDto> members(AuthenticatedUser principal) {
		return users.findCompanyMembers(principal.organizationId(), COMPANY_ROLES);
	}

	public UUID invite(CompanyMemberInvitationRequest request, AuthenticatedUser principal) {
		DomainGuard.require(invitableBy(principal).contains(request.role()), "Não pode convidar uma pessoa com este nível de acesso.");
		EmailAddress email = EmailAddress.of(request.email());
		if (users.existsByEmail(email.value())) {
			throw new ResourceConflictException(EMAIL_TAKEN);
		}
		String name = request.name().strip();
		String subject = createIdentity(name, email);
		UUID memberId = persist(principal.organizationId(), name, email, request.role(), subject);
		identities.sendActivation(subject);
		return memberId;
	}

	public void deactivate(UUID memberId, AuthenticatedUser principal) {
		User member = users.findById(memberId)
				.filter(user -> user.getOrganizationId().equals(principal.organizationId()))
				.filter(user -> user.roles().stream().anyMatch(COMPANY_ROLES::contains))
				.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		DomainGuard.require(!member.getId().equals(principal.id()), "Não pode desativar a sua própria conta.");
		INVITABLE_BY_ADMINISTRATOR.keySet().stream().filter(member::hasRole)
				.forEach(administratorRole -> ensureNotLastAdministrator(member.getOrganizationId(), administratorRole));
		provisioning.suspend(member.getId(), DEACTIVATION_REASON, principal);
	}

	private void ensureNotLastAdministrator(UUID organizationId, UserRole administratorRole) {
		DomainGuard.require(users.countActiveWithRole(organizationId, administratorRole) > 1, "Não pode desativar o último administrador da empresa.");
	}

	private String createIdentity(String name, EmailAddress email) {
		try {
			return identities.create(name, email);
		}
		catch (ResourceConflictException exception) {
			throw new ResourceConflictException(EMAIL_TAKEN);
		}
	}

	private UUID persist(UUID organizationId, String name, EmailAddress email, UserRole role, String subject) {
		try {
			return transactions.execute(status -> {
				User member = new User(organizationId, name, email, Set.of(role));
				member.linkIdentity(subject);
				return users.saveAndFlush(member).getId();
			});
		}
		catch (RuntimeException exception) {
			identities.discard(subject);
			throw exception;
		}
	}

	private static Set<UserRole> invitableBy(AuthenticatedUser principal) {
		return principal.roles().stream()
				.map(role -> Optional.ofNullable(INVITABLE_BY_ADMINISTRATOR.get(role)).orElse(Set.of()))
				.flatMap(Set::stream)
				.collect(Collectors.toUnmodifiableSet());
	}

}

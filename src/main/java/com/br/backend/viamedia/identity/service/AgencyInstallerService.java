package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.PhoneNumber;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.dto.AgencyInstallersDto;
import com.br.backend.viamedia.identity.dto.CompanyMemberDto;
import com.br.backend.viamedia.identity.dto.InstallerInviteDto;
import com.br.backend.viamedia.identity.dto.InstallerInvitedEvent;
import com.br.backend.viamedia.identity.dto.InstallerLinkedEvent;
import com.br.backend.viamedia.identity.dto.InstallerRegistrationDto;
import com.br.backend.viamedia.identity.dto.InstallerRegistrationRequest;
import com.br.backend.viamedia.identity.entity.AccountInvite;
import com.br.backend.viamedia.identity.enums.AccountInviteKind;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.repository.AccountInviteRepository;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.organization.dto.AgencyInstallerDto;
import com.br.backend.viamedia.organization.dto.InstallerLookupDto;
import com.br.backend.viamedia.organization.service.OrganizationQueryService;
import com.br.backend.viamedia.organization.service.OrganizationRegistrationService;
import com.br.backend.viamedia.plan.enums.PlanFeature;
import com.br.backend.viamedia.plan.service.PlanQueryService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Instaladores da empresa de publicidade (T-02.06, US-06.02). A agência vem sempre da sessão; o instalador nunca se
 * regista sozinho.
 * <ul>
 * <li>Lista os instaladores que trabalham com a agência (com as pessoas de cada um) e os convites por aceitar.</li>
 * <li>Pesquisa um instalador pelo NIF e diz se já trabalha com a agência.</li>
 * <li>Regista pelo NIF: se o instalador já existe (por trabalhar para outra agência), fica só ligado também a esta e
 * publica {@link InstallerLinkedEvent}; senão cria o convite de ativação ({@code INSTALLER}, válido 7 dias, só o resumo
 * do token é guardado), que ao ser aceite (T-00.04) cria a empresa já ligada a esta agência, e publica
 * {@link InstallerInvitedEvent} com o caminho do link para os avisos (RNF-09). Exige a função Instaladores no plano.</li>
 * <li>Remove a ligação do instalador à agência; um instalador que não trabalha com ela responde como não
 * encontrado.</li>
 * </ul>
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 19/12/2026
 */
@Service
@RequiredArgsConstructor
public class AgencyInstallerService {

	private static final Duration INVITE_VALIDITY = Duration.ofDays(7);

	private static final int TOKEN_BYTES = 32;

	private static final SecureRandom RANDOM = new SecureRandom();

	private static final String ACTIVATION_PATH = "/ativar/";

	private static final String NIF_FIELD = "nif";

	private static final String COMPANY_NAME_FIELD = "companyName";

	private static final String NAME_FIELD = "name";

	private static final String EMAIL_FIELD = "email";

	private static final String PHONE_FIELD = "phone";

	private static final String INVALID_NIF = "NIF inválido: confira os algarismos.";

	private static final String EMAIL_TAKEN = "Já existe uma conta com este e-mail.";

	private final OrganizationQueryService organizationQueries;

	private final OrganizationRegistrationService organizationRegistration;

	private final PlanQueryService plans;

	private final AccountInviteRepository invites;

	private final UserRepository users;

	private final TransactionTemplate transactions;

	private final ApplicationEventPublisher events;

	public AgencyInstallersDto list(AuthenticatedUser principal) {
		UUID agencyOrgId = principal.organizationId();
		List<AgencyInstallerDto> linked = organizationQueries.agencyInstallers(agencyOrgId);
		linked.forEach(this::fillUsers);
		return new AgencyInstallersDto(linked, invites.findPendingInstallerInvites(agencyOrgId));
	}

	public InstallerLookupDto lookup(String nif, AuthenticatedUser principal) {
		TaxNumber taxNumber = parsed(() -> TaxNumber.of(nif)).orElseThrow(() -> new InvalidFieldsException(Map.of(NIF_FIELD, INVALID_NIF)));
		return organizationQueries.installer(principal.organizationId(), taxNumber)
				.orElseThrow(() -> new ResourceNotFoundException("Não há nenhum instalador com este NIF. Envie-lhe um convite."));
	}

	public InstallerRegistrationDto register(InstallerRegistrationRequest request, AuthenticatedUser principal) {
		UUID agencyOrgId = principal.organizationId();
		boolean allowed = organizationQueries.planId(agencyOrgId).filter(planId -> plans.includes(planId, PlanFeature.INSTALLERS)).isPresent();
		DomainGuard.require(allowed, "A gestão de instaladores não está incluída no seu plano.");
		TaxNumber taxNumber = parsed(() -> TaxNumber.of(request.nif())).orElseThrow(() -> new InvalidFieldsException(Map.of(NIF_FIELD, INVALID_NIF)));
		Optional<InstallerLookupDto> existing = organizationQueries.installer(agencyOrgId, taxNumber);
		if (existing.isPresent()) {
			return link(existing.orElseThrow(), principal);
		}
		return invite(taxNumber, request, principal);
	}

	public void unlink(UUID installerOrgId, AuthenticatedUser principal) {
		organizationRegistration.unlinkInstaller(installerOrgId, principal.organizationId());
	}

	private InstallerRegistrationDto link(InstallerLookupDto installer, AuthenticatedUser principal) {
		if (installer.isLinked()) {
			throw new ResourceConflictException("Este instalador já trabalha com a sua empresa.");
		}
		organizationRegistration.linkInstaller(installer.getId(), principal.organizationId());
		events.publishEvent(new InstallerLinkedEvent(installer.getId(), principal.organizationId(), principal.id()));
		AgencyInstallerDto linked = organizationQueries.agencyInstallers(principal.organizationId()).stream()
				.filter(candidate -> candidate.getId().equals(installer.getId()))
				.findFirst()
				.orElseThrow();
		fillUsers(linked);
		return new InstallerRegistrationDto(linked, null, null);
	}

	private InstallerRegistrationDto invite(TaxNumber taxNumber, InstallerRegistrationRequest request, AuthenticatedUser principal) {
		UUID agencyOrgId = principal.organizationId();
		Map<String, String> problems = new LinkedHashMap<>();
		report(problems, NIF_FIELD, invites.existsPendingInstallerInvite(agencyOrgId, taxNumber.value()), "Já enviou um convite a este instalador.");
		Optional<String> companyName = present(request.companyName());
		report(problems, COMPANY_NAME_FIELD, companyName.isEmpty(), "Indique o nome da empresa instaladora.");
		Optional<String> name = present(request.name());
		report(problems, NAME_FIELD, name.isEmpty(), "Indique o nome da pessoa a convidar.");
		Optional<EmailAddress> email = present(request.email()).flatMap(text -> parsed(() -> EmailAddress.of(text)));
		report(problems, EMAIL_FIELD, email.isEmpty(), "Indique um e-mail válido.");
		report(problems, EMAIL_FIELD, email.filter(address -> users.existsByEmail(address.value())).isPresent(), EMAIL_TAKEN);
		Optional<PhoneNumber> phone = present(request.phone()).flatMap(text -> parsed(() -> PhoneNumber.of(text)));
		report(problems, PHONE_FIELD, phone.isEmpty(), "Indique um telefone válido.");
		if (!problems.isEmpty()) {
			throw new InvalidFieldsException(problems);
		}
		String token = newToken();
		Instant expiresAt = Instant.now().plus(INVITE_VALIDITY).truncatedTo(ChronoUnit.MICROS);
		UUID inviteId = persist(() -> {
			AccountInvite invite = new AccountInvite(AccountInviteKind.INSTALLER, name.orElseThrow(), email.orElseThrow(), Set.of(UserRole.INSTALLER),
					Sha256Digest.digestOf(token), expiresAt, principal.id());
			invite.describeCompany(companyName.orElseThrow(), taxNumber, phone.orElseThrow(), agencyOrgId);
			return invites.saveAndFlush(invite).getId();
		});
		String activationPath = ACTIVATION_PATH + token;
		events.publishEvent(new InstallerInvitedEvent(inviteId, agencyOrgId, email.orElseThrow().value(), activationPath));
		return new InstallerRegistrationDto(null, invites.findPendingInstallerInvite(agencyOrgId, inviteId).orElseThrow(), activationPath);
	}

	private UUID persist(Supplier<UUID> write) {
		try {
			return transactions.execute(status -> write.get());
		}
		catch (DataIntegrityViolationException exception) {
			throw new ResourceConflictException("Já existe um convite por aceitar para este e-mail.");
		}
	}

	private void fillUsers(AgencyInstallerDto installer) {
		installer.setUsers(users.findCompanyMembers(installer.getId(), Set.of(UserRole.INSTALLER)).stream().map(CompanyMemberDto::getName).toList());
	}

	private static String newToken() {
		byte[] bytes = new byte[TOKEN_BYTES];
		RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private static Optional<String> present(String text) {
		return Optional.ofNullable(text).map(String::strip).filter(stripped -> !stripped.isEmpty());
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

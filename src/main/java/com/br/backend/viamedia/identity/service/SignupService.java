package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.vo.ContactPerson;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.PhoneNumber;
import com.br.backend.viamedia.commons.vo.PostalAddress;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.identity.config.LegalProperties;
import com.br.backend.viamedia.identity.dto.OrganizationSignedUpEvent;
import com.br.backend.viamedia.identity.dto.SignupDto;
import com.br.backend.viamedia.identity.dto.SignupRequest;
import com.br.backend.viamedia.identity.entity.SignupTrack;
import com.br.backend.viamedia.identity.entity.TermsAcceptance;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.SignupFunnelType;
import com.br.backend.viamedia.identity.repository.SignupTrackRepository;
import com.br.backend.viamedia.identity.repository.TermsAcceptanceRepository;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.organization.dto.CompanyRegistration;
import com.br.backend.viamedia.organization.enums.AccountApproval;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.service.OrganizationRegistrationService;
import com.br.backend.viamedia.plan.service.PlanQueryService;
import com.br.backend.viamedia.security.dto.KeycloakUserRepresentation;
import com.br.backend.viamedia.security.enums.KeycloakRequiredAction;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.security.keycloak.KeycloakIntegrationException;
import com.br.backend.viamedia.security.turnstile.TurnstileClient;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Cadastro público de uma empresa (T-00.02): agência, marca com contrato direto ou frota cria a conta sozinha.
 * <ol>
 * <li>Confirma o anti-bot (Cloudflare Turnstile), quando está ligado.</li>
 * <li>Confere os dados: NIF com dígito de controlo e livre no tipo de conta, e-mail da empresa e do responsável
 * livres, plano ativo (agências e marcas diretas) e aceite dos termos. Os erros vêm por campo.</li>
 * <li>Cria a identidade do responsável no Keycloak, sem senha.</li>
 * <li>Numa só transação grava a conta por validar ({@code PENDING}), o responsável como administrador da conta, o
 * aceite dos termos com as versões em vigor e, se vier o id do funil, a conclusão do registo. Se a gravação
 * falhar, a identidade é apagada.</li>
 * <li>Envia o e-mail de ativação (confirmar o e-mail e definir a senha); uma falha fica no log e o e-mail pode
 * ser reenviado pela administração.</li>
 * <li>Publica {@link OrganizationSignedUpEvent}, para os avisos à Operações Via Media (RNF-09).</li>
 * </ol>
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(LegalProperties.class)
public class SignupService {

	private static final Logger LOGGER = LoggerFactory.getLogger(SignupService.class);

	private static final List<KeycloakRequiredAction> ACTIVATION = List.of(KeycloakRequiredAction.VERIFY_EMAIL, KeycloakRequiredAction.UPDATE_PASSWORD);

	private static final String TYPE_FIELD = "type";

	private static final String NIF_FIELD = "nif";

	private static final String COMPANY_EMAIL_FIELD = "companyEmail";

	private static final String EMAIL_FIELD = "email";

	private static final String PHONE_FIELD = "phone";

	private static final String DIRECT_BRAND_FIELD = "directBrand";

	private static final String PLAN_FIELD = "planId";

	private static final String CAPTCHA_FIELD = "captchaToken";

	private static final String EMAIL_TAKEN = "Já existe uma pessoa com este e-mail. Entre com ela ou recupere a senha.";

	private final OrganizationRegistrationService organizations;

	private final PlanQueryService plans;

	private final UserRepository users;

	private final TermsAcceptanceRepository termsAcceptances;

	private final SignupTrackRepository tracks;

	private final KeycloakAdminClient keycloak;

	private final TurnstileClient turnstile;

	private final TransactionTemplate transactions;

	private final ApplicationEventPublisher events;

	private final LegalProperties legal;

	public SignupDto signUp(SignupRequest request, String remoteAddress) {
		if (!turnstile.isHuman(request.captchaToken(), remoteAddress)) {
			throw new InvalidFieldsException(Map.of(CAPTCHA_FIELD, "Confirme que não é um robô e tente de novo."));
		}
		CompanyRegistration company = validated(request);
		EmailAddress holderEmail = company.manager().email();
		String subject = createIdentity(company.manager().name(), holderEmail);
		UUID organizationId = persist(request, company, subject);
		sendActivation(subject);
		events.publishEvent(new OrganizationSignedUpEvent(organizationId, company.type(), company.name(), company.directBrand()));
		return new SignupDto(organizationId, AccountApproval.PENDING, holderEmail.value());
	}

	private CompanyRegistration validated(SignupRequest request) {
		SignupFunnelType type = request.type();
		if (!type.isCompanySignup()) {
			throw new InvalidFieldsException(Map.of(TYPE_FIELD, "O motorista independente regista-se na app da Via Media."));
		}
		OrganizationType organizationType = type.getOrganizationType();
		boolean directBrand = Boolean.TRUE.equals(request.directBrand());
		Map<String, String> problems = new LinkedHashMap<>();
		Optional<TaxNumber> taxNumber = parsed(() -> TaxNumber.of(request.nif()));
		report(problems, NIF_FIELD, taxNumber.isEmpty(), "NIF inválido: confira os algarismos.");
		report(problems, NIF_FIELD, taxNumber.filter(nif -> organizations.isTaxNumberTaken(organizationType, nif)).isPresent(),
				"Já existe uma conta deste tipo com este NIF.");
		Optional<EmailAddress> companyEmail = parsed(() -> EmailAddress.of(request.companyEmail()));
		report(problems, COMPANY_EMAIL_FIELD, companyEmail.isEmpty(), "E-mail inválido.");
		report(problems, COMPANY_EMAIL_FIELD, companyEmail.filter(organizations::isEmailTaken).isPresent(), "Já existe uma conta com este e-mail.");
		Optional<EmailAddress> holderEmail = parsed(() -> EmailAddress.of(request.email()));
		report(problems, EMAIL_FIELD, holderEmail.isEmpty(), "E-mail inválido.");
		report(problems, EMAIL_FIELD, holderEmail.filter(email -> users.existsByEmail(email.value())).isPresent(), EMAIL_TAKEN);
		Optional<PhoneNumber> phone = parsed(() -> PhoneNumber.of(request.phone()));
		report(problems, PHONE_FIELD, phone.isEmpty(), "Telefone inválido.");
		report(problems, DIRECT_BRAND_FIELD, directBrand && organizationType != OrganizationType.AGENCY,
				"Só uma empresa de publicidade pode ser uma marca com contrato direto.");
		Optional<UUID> planId = Optional.ofNullable(request.planId()).filter(chosen -> type.isPlanChosen());
		report(problems, PLAN_FIELD, type.isPlanChosen() && planId.filter(plans::isSelectable).isEmpty(), "Escolha um dos planos disponíveis.");
		if (!problems.isEmpty()) {
			throw new InvalidFieldsException(problems);
		}
		PostalAddress address = new PostalAddress(request.address().strip(), request.postalCode(), request.district().strip(), request.municipality().strip());
		ContactPerson manager = new ContactPerson(request.name().strip(), holderEmail.orElseThrow(), phone.orElseThrow());
		return new CompanyRegistration(organizationType, request.companyName().strip(), taxNumber.orElseThrow(), companyEmail.orElseThrow(), address, manager,
				directBrand, planId);
	}

	private String createIdentity(String name, EmailAddress email) {
		try {
			return keycloak.createUser(KeycloakUserRepresentation.newUser(email.value(), name, ACTIVATION));
		}
		catch (ResourceConflictException exception) {
			throw new InvalidFieldsException(Map.of(EMAIL_FIELD, EMAIL_TAKEN));
		}
	}

	private UUID persist(SignupRequest request, CompanyRegistration company, String subject) {
		try {
			return transactions.execute(status -> {
				UUID organizationId = organizations.registerCompany(company);
				UUID holderId = users.save(accountHolder(request.type(), organizationId, company.manager(), subject)).getId();
				termsAcceptances.save(new TermsAcceptance(holderId, legal.termsVersion(), legal.privacyVersion()));
				Optional.ofNullable(request.trackId()).flatMap(tracks::findById).filter(SignupTrack::isOpen).ifPresent(track -> track.complete(organizationId));
				return organizationId;
			});
		}
		catch (DataIntegrityViolationException exception) {
			discardIdentity(subject);
			throw new ResourceConflictException("Já existe uma conta com estes dados. Confira o NIF e os e-mails.");
		}
		catch (RuntimeException exception) {
			discardIdentity(subject);
			throw exception;
		}
	}

	private void sendActivation(String subject) {
		try {
			keycloak.sendActionsEmail(subject, ACTIVATION);
		}
		catch (KeycloakIntegrationException exception) {
			LOGGER.warn("A conta foi criada mas o e-mail de ativação falhou; pode ser reenviado pela administração.", exception);
		}
	}

	private void discardIdentity(String subject) {
		try {
			keycloak.deleteUser(subject);
		}
		catch (KeycloakIntegrationException exception) {
			LOGGER.error("Identidade órfã no Keycloak após falha ao gravar o cadastro: {}", subject, exception);
		}
	}

	private static User accountHolder(SignupFunnelType type, UUID organizationId, ContactPerson manager, String subject) {
		User holder = new User(organizationId, manager.name(), manager.email(), Set.of(type.getAccountHolderRole()));
		holder.changeProfile(manager.name(), manager.phone(), null);
		holder.linkIdentity(subject);
		return holder;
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

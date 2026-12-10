package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.InvalidFieldsException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.vo.ContactPerson;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.commons.vo.LicensePlate;
import com.br.backend.viamedia.commons.vo.Locality;
import com.br.backend.viamedia.commons.vo.PhoneNumber;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.fleet.dto.CatalogEntry;
import com.br.backend.viamedia.fleet.dto.VehicleDataRequest;
import com.br.backend.viamedia.fleet.dto.VehicleModelRequest;
import com.br.backend.viamedia.fleet.dto.VehicleModelRequestedEvent;
import com.br.backend.viamedia.fleet.dto.VehicleRegistration;
import com.br.backend.viamedia.fleet.service.VehicleCatalogService;
import com.br.backend.viamedia.fleet.service.VehicleRegistrationService;
import com.br.backend.viamedia.fleet.service.VehicleRequestService;
import com.br.backend.viamedia.fleet.vo.VehicleSpecification;
import com.br.backend.viamedia.identity.config.LegalProperties;
import com.br.backend.viamedia.identity.dto.IndependentSignupDto;
import com.br.backend.viamedia.identity.dto.IndependentSignupRequest;
import com.br.backend.viamedia.identity.dto.OrganizationSignedUpEvent;
import com.br.backend.viamedia.identity.entity.SignupTrack;
import com.br.backend.viamedia.identity.entity.TermsAcceptance;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.identity.repository.SignupTrackRepository;
import com.br.backend.viamedia.identity.repository.TermsAcceptanceRepository;
import com.br.backend.viamedia.identity.repository.UserRepository;
import com.br.backend.viamedia.locality.service.LocalityQueryService;
import com.br.backend.viamedia.organization.enums.AccountApproval;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.organization.service.BankAccountService;
import com.br.backend.viamedia.organization.service.OrganizationRegistrationService;
import com.br.backend.viamedia.security.turnstile.TurnstileClient;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Year;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Cadastro público do motorista independente (T-00.03, US-02.02). Cria, numa só transação, a conta
 * {@code INDEPENDENT} por validar ({@code PENDING}) com o próprio motorista ({@code INDEPENDENT_DRIVER}), o aceite dos
 * termos, o IBAN pendente à espera do comprovativo e o primeiro veículo por validar ({@code PENDING_DOCS}), conduzido
 * pelo motorista e já com as categorias do catálogo. Só aceita NIF de pessoa (começa por 1, 2 ou 3) e carros até
 * {@value VehicleCatalogService#MAXIMUM_AGE} anos; qualquer carro particular serve, não só TVDE. Se a marca ou o modelo
 * não estão na lista, o veículo fica sem categorias e nasce o pedido de inclusão à Via Media. A identidade é criada no
 * Keycloak antes da gravação (e apagada se esta falhar) e recebe o e-mail para confirmar o e-mail e definir a senha.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class IndependentSignupService {

	private static final String CAPTCHA_FIELD = "captchaToken";

	private static final String NIF_FIELD = "nif";

	private static final String EMAIL_FIELD = "email";

	private static final String PHONE_FIELD = "phone";

	private static final String IBAN_FIELD = "iban";

	private static final String PLATE_FIELD = "vehicle.plate";

	private static final String YEAR_FIELD = "vehicle.manufactureYear";

	private static final String MUNICIPALITY_FIELD = "vehicle.municipality";

	private static final String EMAIL_TAKEN = "Já existe uma pessoa com este e-mail. Entre com ela ou recupere a senha.";

	private final OrganizationRegistrationService organizations;

	private final BankAccountService bankAccounts;

	private final VehicleCatalogService catalog;

	private final VehicleRegistrationService vehicles;

	private final VehicleRequestService vehicleRequests;

	private final LocalityQueryService localities;

	private final UserRepository users;

	private final TermsAcceptanceRepository termsAcceptances;

	private final SignupTrackRepository tracks;

	private final InvitedIdentityService identities;

	private final TurnstileClient turnstile;

	private final TransactionTemplate transactions;

	private final ApplicationEventPublisher events;

	private final LegalProperties legal;

	public IndependentSignupDto signUp(IndependentSignupRequest request, String remoteAddress) {
		if (!turnstile.isHuman(request.captchaToken(), remoteAddress)) {
			throw new InvalidFieldsException(Map.of(CAPTCHA_FIELD, "Confirme que não é um robô e tente de novo."));
		}
		Registration registration = validated(request);
		String subject = createIdentity(registration.driver());
		Created created = persist(request, registration, subject);
		identities.sendActivation(subject);
		events.publishEvent(new OrganizationSignedUpEvent(created.organizationId(), OrganizationType.INDEPENDENT, registration.driver().name(), false));
		created.modelRequestId().ifPresent(requestId -> events.publishEvent(new VehicleModelRequestedEvent(requestId, created.organizationId(),
				request.vehicle().brand().strip(), request.vehicle().model().strip())));
		return new IndependentSignupDto(created.organizationId(), AccountApproval.PENDING, registration.driver().email().value(), created.vehicleId(),
				created.modelRequestId().orElse(null));
	}

	private Registration validated(IndependentSignupRequest request) {
		VehicleDataRequest vehicle = request.vehicle();
		Map<String, String> problems = new LinkedHashMap<>();
		Optional<TaxNumber> taxNumber = parsed(() -> TaxNumber.of(request.nif()));
		report(problems, NIF_FIELD, taxNumber.isEmpty(), "NIF inválido: confira os algarismos.");
		report(problems, NIF_FIELD, taxNumber.filter(nif -> !nif.isPerson()).isPresent(),
				"Indique o seu NIF pessoal (começa por 1, 2 ou 3): o NIF de uma empresa não é aceite.");
		report(problems, NIF_FIELD, taxNumber.filter(nif -> organizations.isTaxNumberTaken(OrganizationType.INDEPENDENT, nif)).isPresent(),
				"Já existe um motorista independente com este NIF. Entre com a sua conta.");
		Optional<EmailAddress> email = parsed(() -> EmailAddress.of(request.email()));
		report(problems, EMAIL_FIELD, email.isEmpty(), "E-mail inválido.");
		report(problems, EMAIL_FIELD, email.filter(address -> users.existsByEmail(address.value()) || organizations.isEmailTaken(address)).isPresent(),
				EMAIL_TAKEN);
		Optional<PhoneNumber> phone = parsed(() -> PhoneNumber.of(request.phone()));
		report(problems, PHONE_FIELD, phone.isEmpty(), "Telefone inválido.");
		Optional<Iban> iban = parsed(() -> Iban.of(request.iban()));
		report(problems, IBAN_FIELD, iban.isEmpty(), "IBAN inválido: confira as letras e os algarismos.");
		Optional<LicensePlate> plate = parsed(() -> LicensePlate.of(vehicle.plate()));
		report(problems, PLATE_FIELD, plate.isEmpty(), "Matrícula inválida: use o formato AA-00-AA.");
		report(problems, PLATE_FIELD, plate.filter(vehicles::isPlateTaken).isPresent(), "Esta matrícula já está registada na Via Media.");
		short year = vehicle.manufactureYear();
		report(problems, YEAR_FIELD, year > Year.now().getValue(), "O ano do carro não pode ser no futuro.");
		report(problems, YEAR_FIELD, VehicleCatalogService.isTooOld(year),
				"O carro tem mais de " + VehicleCatalogService.MAXIMUM_AGE + " anos: só são aceites carros até " + VehicleCatalogService.MAXIMUM_AGE + " anos.");
		report(problems, MUNICIPALITY_FIELD, !localities.isKnown(vehicle.district(), vehicle.municipality()), "Escolha o distrito e o concelho da lista.");
		if (!problems.isEmpty()) {
			throw new InvalidFieldsException(problems);
		}
		Optional<CatalogEntry> entry = catalog.find(vehicle.brand(), vehicle.model());
		VehicleSpecification specification = new VehicleSpecification(entry.map(CatalogEntry::brand).orElse(vehicle.brand().strip()),
				entry.map(CatalogEntry::model).orElse(vehicle.model().strip()), year, vehicle.bodyType().name());
		VehicleRegistration registration = new VehicleRegistration(plate.orElseThrow(), specification,
				Locality.of(vehicle.district().strip(), vehicle.municipality().strip()), blankToNull(vehicle.habitualZone()), entry);
		ContactPerson driver = new ContactPerson(request.name().strip(), email.orElseThrow(), phone.orElseThrow());
		return new Registration(driver, taxNumber.orElseThrow(), iban.orElseThrow(), registration);
	}

	private String createIdentity(ContactPerson driver) {
		try {
			return identities.create(driver.name(), driver.email());
		}
		catch (ResourceConflictException exception) {
			throw new InvalidFieldsException(Map.of(EMAIL_FIELD, EMAIL_TAKEN));
		}
	}

	private Created persist(IndependentSignupRequest request, Registration registration, String subject) {
		try {
			return transactions.execute(status -> {
				UUID organizationId = organizations.registerIndependent(registration.driver(), registration.taxNumber(), request.vatRegime());
				UUID driverId = users.save(driver(organizationId, registration.driver(), subject)).getId();
				termsAcceptances.save(new TermsAcceptance(driverId, legal.termsVersion(), legal.privacyVersion()));
				bankAccounts.requestOnSignup(organizationId, registration.iban(), driverId);
				UUID vehicleId = vehicles.register(organizationId, driverId, registration.vehicle());
				Optional<UUID> modelRequestId = Optional.of(registration.vehicle()).filter(vehicle -> vehicle.catalogEntry().isEmpty())
						.map(vehicle -> vehicleRequests.requestOnSignup(organizationId, driverId,
								new VehicleModelRequest(vehicle.specification().brand(), vehicle.specification().model(), request.vehicle().modelRequestNote())));
				Optional.ofNullable(request.trackId()).flatMap(tracks::findById).filter(SignupTrack::isOpen).ifPresent(track -> track.complete(organizationId));
				return new Created(organizationId, vehicleId, modelRequestId);
			});
		}
		catch (DataIntegrityViolationException exception) {
			identities.discard(subject);
			throw new ResourceConflictException("Já existe uma conta com estes dados. Confira o NIF, o e-mail e a matrícula.");
		}
		catch (RuntimeException exception) {
			identities.discard(subject);
			throw exception;
		}
	}

	private static User driver(UUID organizationId, ContactPerson person, String subject) {
		User driver = new User(organizationId, person.name(), person.email(), Set.of(UserRole.INDEPENDENT_DRIVER));
		driver.changeProfile(person.name(), person.phone(), null);
		driver.linkIdentity(subject);
		return driver;
	}

	private static String blankToNull(String text) {
		return Optional.ofNullable(text).map(String::strip).filter(value -> !value.isEmpty()).orElse(null);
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

	private record Registration(ContactPerson driver, TaxNumber taxNumber, Iban iban, VehicleRegistration vehicle) {
	}

	private record Created(UUID organizationId, UUID vehicleId, Optional<UUID> modelRequestId) {
	}

}

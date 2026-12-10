package com.br.backend.viamedia.identity;

import com.br.backend.viamedia.fleet.dto.VehicleModelRequestDecidedEvent;
import com.br.backend.viamedia.fleet.dto.VehicleModelRequestedEvent;
import com.br.backend.viamedia.identity.dto.OrganizationSignedUpEvent;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.enums.OrganizationType;
import com.br.backend.viamedia.security.dto.KeycloakUserRepresentation;
import com.br.backend.viamedia.security.enums.KeycloakRequiredAction;
import com.br.backend.viamedia.security.keycloak.KeycloakAdminClient;
import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Year;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.greaterThan;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes do cadastro do motorista independente (T-00.03): a conta, o IBAN e o veículo ficam pendentes de validação,
 * um NIF de empresa é recusado, o catálogo da Uber dá as marcas, os modelos e as categorias, um modelo fora da lista
 * gera o pedido de inclusão (que a Via Media decide), e depois de entrar o motorista envia o comprovativo do IBAN e
 * os documentos, só com os seus ficheiros e os seus veículos. O Keycloak é simulado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
class IndependentDriverTests extends SecurityTestSupport {

	private static final String IBAN = "PT50000201231234567890154";

	@Autowired
	MockMvc mvc;

	@Autowired
	JsonMapper json;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	ApplicationEvents events;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void catalogListsTheUberBrandsTheModelsAndTheBodyTypesWithoutSession() throws Exception {
		JsonNode catalog = json.readTree(mvc.perform(get("/api/v1/vehicle-catalog"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CACHE_CONTROL, "max-age=3600, public"))
				.andExpect(jsonPath("$.length()", greaterThan(70)))
				.andReturn().getResponse().getContentAsString());
		JsonNode tesla = model(catalog, "Tesla", "Model 3");
		assertThat(tesla.get("categories").valueStream().map(JsonNode::asString).toList()).containsExactly("STANDARD", "GREEN", "PREMIUM");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM vehicle_catalog_model WHERE source = 'UBER'", Integer.class)).isGreaterThanOrEqualTo(786);
		mvc.perform(get("/api/v1/vehicle-catalog/body-types"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].code").value(contains("SEDAN", "HATCHBACK", "STATION_WAGON", "SUV", "MPV")))
				.andExpect(jsonPath("$[2].label").value("Carrinha"));
	}

	@Test
	void completedSignupLeavesTheAccountTheIbanAndTheVehiclePending() throws Exception {
		String subject = givenNewIdentity();
		Map<String, Object> body = signup();
		JsonNode created = json.readTree(signUp(body)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.approval").value("PENDING"))
				.andExpect(jsonPath("$.modelRequestId").doesNotExist())
				.andReturn().getResponse().getContentAsString());
		UUID organizationId = UUID.fromString(created.get("organizationId").asString());
		assertThat(jdbc.queryForMap("SELECT type, approval, nif, vat_regime, payment_model, iban FROM organization WHERE id = ?", organizationId))
				.containsEntry("type", "INDEPENDENT").containsEntry("approval", "PENDING").containsEntry("nif", body.get("nif"))
				.containsEntry("vat_regime", "NORMAL").containsEntry("payment_model", "DIRECT").containsEntry("iban", null);
		Map<String, Object> driver = jdbc.queryForMap("SELECT usr.id, usr.organization_id, rol.role FROM \"user\" usr JOIN user_role rol ON rol.user_id = usr.id "
				+ "WHERE usr.external_subject = ?", subject);
		assertThat(driver).containsEntry("organization_id", organizationId).containsEntry("role", "INDEPENDENT_DRIVER");
		assertThat(jdbc.queryForMap("SELECT iban, status, proof_file_id FROM iban_request WHERE organization_id = ?", organizationId))
				.containsEntry("iban", IBAN).containsEntry("status", "PENDING").containsEntry("proof_file_id", null);
		Map<String, Object> vehicle = jdbc.queryForMap("SELECT id, plate, brand, model, body_type, status, driver_id FROM vehicle WHERE owner_org_id = ?", organizationId);
		assertThat(vehicle).containsEntry("status", "PENDING_DOCS").containsEntry("body_type", "SEDAN").containsEntry("brand", "Tesla").containsEntry("model", "Model 3")
				.containsEntry("driver_id", driver.get("id")).containsEntry("id", UUID.fromString(created.get("vehicleId").asString()));
		assertThat(jdbc.queryForList("SELECT category FROM vehicle_category WHERE vehicle_id = ?", String.class, vehicle.get("id")))
				.containsExactlyInAnyOrder("STANDARD", "GREEN", "PREMIUM");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM terms_acceptance WHERE user_id = ?", Integer.class, driver.get("id"))).isEqualTo(1);
		verify(keycloak).sendActionsEmail(subject, List.of(KeycloakRequiredAction.VERIFY_EMAIL, KeycloakRequiredAction.UPDATE_PASSWORD));
		assertThat(events.stream(OrganizationSignedUpEvent.class)).singleElement().extracting(OrganizationSignedUpEvent::type)
				.isEqualTo(OrganizationType.INDEPENDENT);
	}

	@Test
	void companyTaxNumberAndInvalidDataAreRefusedWithoutCreatingAnything() throws Exception {
		Map<String, Object> body = signup();
		body.put("nif", validTaxNumber("5"));
		body.put("iban", "PT50 0000 0000");
		Map<String, Object> vehicle = vehicle();
		vehicle.put("manufactureYear", Year.now().getValue() - 9);
		vehicle.put("municipality", "Porto");
		body.put("vehicle", vehicle);
		signUp(body)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.nif").value("Indique o seu NIF pessoal (começa por 1, 2 ou 3): o NIF de uma empresa não é aceite."))
				.andExpect(jsonPath("$.fields.iban").exists())
				.andExpect(jsonPath("$.fields['vehicle.manufactureYear']").value("O carro tem mais de 8 anos: só são aceites carros até 8 anos."))
				.andExpect(jsonPath("$.fields['vehicle.municipality']").value("Escolha o distrito e o concelho da lista."));
		givenNewIdentity();
		Map<String, Object> first = signup();
		signUp(first).andExpect(status().isCreated());
		Map<String, Object> samePlate = signup();
		((Map<String, Object>) samePlate.get("vehicle")).put("plate", ((Map<?, ?>) first.get("vehicle")).get("plate"));
		signUp(samePlate)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields['vehicle.plate']").value("Esta matrícula já está registada na Via Media."));
		verify(keycloak).createUser(any(KeycloakUserRepresentation.class));
	}

	@Test
	void modelOutsideTheListIsRequestedAndClassifiedWhenViaMediaAddsIt() throws Exception {
		String subject = givenNewIdentity();
		Map<String, Object> body = signup();
		Map<String, Object> vehicle = vehicle();
		vehicle.put("brand", "Marca Nova " + suffix());
		vehicle.put("model", "Modelo X");
		vehicle.put("modelRequestNote", "Versão elétrica");
		body.put("vehicle", vehicle);
		JsonNode created = json.readTree(signUp(body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
		String requestId = created.get("modelRequestId").asString();
		UUID vehicleId = UUID.fromString(created.get("vehicleId").asString());
		assertThat(jdbc.queryForObject("SELECT count(*) FROM vehicle_category WHERE vehicle_id = ?", Integer.class, vehicleId)).isZero();
		mvc.perform(get("/api/v1/vehicle-requests").header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(requestId))
				.andExpect(jsonPath("$[0].status").value("PENDING"))
				.andExpect(jsonPath("$[0].note").value("Versão elétrica"));
		assertThat(events.stream(VehicleModelRequestedEvent.class)).hasSize(1);

		String admin = bearer(person(Set.of(UserRole.PLATFORM_ADMIN), user -> {
		}), withSecondFactor());
		decide(requestId, Map.of("add", true), admin)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.categories").exists());
		decide(requestId, Map.of("add", true, "categories", List.of("STANDARD", "GREEN")), admin)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ADDED"))
				.andExpect(jsonPath("$.categories", containsInAnyOrder("STANDARD", "GREEN")));
		assertThat(jdbc.queryForList("SELECT category FROM vehicle_category WHERE vehicle_id = ?", String.class, vehicleId))
				.containsExactlyInAnyOrder("STANDARD", "GREEN");
		assertThat(jdbc.queryForObject("SELECT source FROM vehicle_catalog_model WHERE brand = ? AND model = 'Modelo X'", String.class, vehicle.get("brand")))
				.isEqualTo("MANUAL");
		decide(requestId, Map.of("add", false, "note", "Já decidido"), admin).andExpect(status().isUnprocessableContent());
		assertThat(events.stream(VehicleModelRequestDecidedEvent.class)).hasSize(1);
		decide(requestId, Map.of("add", true, "categories", List.of("STANDARD")), bearer(subject)).andExpect(status().isForbidden());
	}

	@Test
	void driverRequestsMissingModelsAndViaMediaRejectsWithAReason() throws Exception {
		String subject = givenNewIdentity();
		signUp(signup()).andExpect(status().isCreated());
		String driver = bearer(subject);
		String brand = "Outra Marca " + suffix();
		requestModel(Map.of("brand", "Tesla", "model", "model 3"), driver)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.model").value("Este modelo já está na lista: escolha-o na lista de modelos."));
		String requestId = json.readTree(requestModel(Map.of("brand", brand, "model", "Sedan"), driver)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andReturn().getResponse().getContentAsString()).get("id").asString();
		requestModel(Map.of("brand", brand, "model", "sedan "), driver).andExpect(status().isConflict());
		String admin = bearer(person(Set.of(UserRole.PLATFORM_ADMIN), user -> {
		}), withSecondFactor());
		decide(requestId, Map.of("add", false), admin).andExpect(jsonPath("$.fields.note").value("Indique o motivo da recusa."));
		decide(requestId, Map.of("add", false, "note", "Modelo não comercializado em Portugal."), admin)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("REJECTED"))
				.andExpect(jsonPath("$.resolution").value("Modelo não comercializado em Portugal."));
		mvc.perform(get("/api/v1/admin/vehicle-requests").param("status", "REJECTED").header(HttpHeaders.AUTHORIZATION, admin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == '" + requestId + "')]").exists());
		requestModel(Map.of("brand", brand, "model", "Sedan"), bearer(person(Set.of(UserRole.AGENCY_ADMIN), user -> {
		}))).andExpect(status().isForbidden());
	}

	@Test
	void afterSigningInTheDriverSendsTheIbanProofAndTheDocuments() throws Exception {
		String subject = givenNewIdentity();
		JsonNode created = json.readTree(signUp(signup()).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
		UUID organizationId = UUID.fromString(created.get("organizationId").asString());
		String vehicleId = created.get("vehicleId").asString();
		UUID driverId = jdbc.queryForObject("SELECT id FROM \"user\" WHERE external_subject = ?", UUID.class, subject);
		String driver = bearer(subject);
		UUID someoneElsesFile = storedFile(jdbc.queryForObject("SELECT id FROM \"user\" WHERE external_subject = ?", UUID.class,
				person(Set.of(UserRole.PLATFORM_OPS), user -> {
				})));
		submitProof(someoneElsesFile, driver).andExpect(status().isNotFound());
		UUID proof = storedFile(driverId);
		submitProof(proof, driver).andExpect(status().isNoContent());
		assertThat(jdbc.queryForObject("SELECT proof_file_id FROM iban_request WHERE organization_id = ?", UUID.class, organizationId)).isEqualTo(proof);
		submitProof(storedFile(driverId), driver).andExpect(status().isConflict());

		submitDocument(Map.of("kind", "CITIZEN_CARD", "frontFileId", storedFile(driverId), "backFileId", storedFile(driverId)), driver)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.ownerType").value("USER"))
				.andExpect(jsonPath("$.ownerId").value(driverId.toString()))
				.andExpect(jsonPath("$.status").value("UPLOADED"));
		submitDocument(Map.of("kind", "VEHICLE_REGISTRATION", "vehicleId", vehicleId, "frontFileId", storedFile(driverId), "backFileId", storedFile(driverId)),
				driver)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.ownerType").value("VEHICLE"))
				.andExpect(jsonPath("$.ownerId").value(vehicleId));
		UUID sameFile = storedFile(driverId);
		submitDocument(Map.of("kind", "VEHICLE_REGISTRATION", "frontFileId", sameFile, "backFileId", sameFile), driver)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.vehicleId").exists());
		submitDocument(Map.of("kind", "VEHICLE_REGISTRATION", "vehicleId", UUID.randomUUID(), "frontFileId", storedFile(driverId), "backFileId",
				storedFile(driverId)), driver).andExpect(status().isNotFound());
		assertThat(jdbc.queryForList("SELECT kind FROM document WHERE organization_id = ?", String.class, organizationId))
				.containsExactlyInAnyOrder("CITIZEN_CARD", "VEHICLE_REGISTRATION");
		mvc.perform(post("/api/v1/documents").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
	}

	private ResultActions signUp(Map<String, Object> body) throws Exception {
		return mvc.perform(post("/api/v1/signup/independent").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
	}

	private ResultActions decide(String requestId, Map<String, Object> body, String token) throws Exception {
		return mvc.perform(post("/api/v1/admin/vehicle-requests/" + requestId + "/decision").header(HttpHeaders.AUTHORIZATION, token)
				.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
	}

	private ResultActions requestModel(Map<String, Object> body, String token) throws Exception {
		return mvc.perform(post("/api/v1/vehicle-requests").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(body)));
	}

	private ResultActions submitProof(UUID fileId, String token) throws Exception {
		return mvc.perform(post("/api/v1/organizations/current/iban-proof").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(Map.of("fileId", fileId))));
	}

	private ResultActions submitDocument(Map<String, Object> body, String token) throws Exception {
		return mvc.perform(post("/api/v1/documents").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(body)));
	}

	private String givenNewIdentity() {
		String subject = UUID.randomUUID().toString();
		when(keycloak.createUser(any(KeycloakUserRepresentation.class))).thenReturn(subject);
		return subject;
	}

	private UUID storedFile(UUID uploadedBy) {
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO stored_file (id, provider, bucket, object_key, url, visibility, original_name, content_type, size_bytes, sha256, uploaded_by, status) "
				+ "VALUES (?, 'CLOUDFLARE_R2', 'privado', ?, ?, 'PRIVATE', 'documento.pdf', 'application/pdf', 10, ?, ?, 'READY')", id, "testes/" + id + ".pdf",
				"https://ficheiros.test/" + id + ".pdf", "a".repeat(64), uploadedBy);
		return id;
	}

	private static JsonNode model(JsonNode catalog, String brand, String model) {
		JsonNode models = catalog.valueStream().filter(node -> node.get("brand").asString().equals(brand)).findFirst().orElseThrow().get("models");
		return models.valueStream().filter(node -> node.get("model").asString().equals(model)).findFirst().orElseThrow();
	}

	private static Map<String, Object> signup() {
		Map<String, Object> body = new HashMap<>();
		body.put("name", "Motorista Independente");
		body.put("email", "independente." + suffix() + "@exemplo.pt");
		body.put("phone", "+351 912 345 678");
		body.put("nif", validTaxNumber("2"));
		body.put("vatRegime", "NORMAL");
		body.put("iban", "PT50 0002 0123 1234 5678 9015 4");
		body.put("vehicle", vehicle());
		body.put("acceptedTerms", true);
		return body;
	}

	private static Map<String, Object> vehicle() {
		Map<String, Object> vehicle = new HashMap<>();
		vehicle.put("plate", plate());
		vehicle.put("brand", "tesla");
		vehicle.put("model", "MODEL 3");
		vehicle.put("manufactureYear", Year.now().getValue() - 2);
		vehicle.put("bodyType", "SEDAN");
		vehicle.put("district", "Lisboa");
		vehicle.put("municipality", "Sintra");
		return vehicle;
	}

	private static String plate() {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		return "" + (char) ('A' + random.nextInt(26)) + (char) ('A' + random.nextInt(26)) + "-" + String.format("%02d", random.nextInt(100)) + "-"
				+ (char) ('A' + random.nextInt(26)) + (char) ('A' + random.nextInt(26));
	}

	private static String suffix() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

	private static String validTaxNumber(String prefix) {
		String base = prefix + String.format("%07d", ThreadLocalRandom.current().nextInt(10_000_000));
		int sum = 0;
		for (int position = 0; position < 8; position++) {
			sum += Character.getNumericValue(base.charAt(position)) * (9 - position);
		}
		return base + (11 - sum % 11) % 11 % 10;
	}

}

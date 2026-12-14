package com.br.backend.viamedia.organization;

import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Iban;
import com.br.backend.viamedia.commons.vo.TaxNumber;
import com.br.backend.viamedia.document.entity.PlatformDocument;
import com.br.backend.viamedia.document.repository.PlatformDocumentRepository;
import com.br.backend.viamedia.identity.entity.User;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.organization.entity.Organization;
import com.br.backend.viamedia.organization.enums.OrganizationType;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes da tela de dados da empresa, documentos e IBAN (T-01.05): a agência, a marca e a frota veem e alteram os
 * dados do cadastro (sem o NIF), enviam a certidão permanente e o documento do gerente e reenviam o recusado, e a
 * frota pede um IBAN novo com o comprovativo, que só vale depois de validado. Ninguém vê os dados de outra conta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class CompanyDataTests extends SecurityTestSupport {

	private static final String VALIDATED_IBAN = "PT50000201231234567890154";

	private static final String NEW_IBAN = "PT73 0035 0000 0001 2345 6789 1";

	private static final String WRONG_CHECK_DIGITS_IBAN = "PT50000201231234567890155";

	@Autowired
	MockMvc mvc;

	@Autowired
	JsonMapper json;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	PlatformDocumentRepository documents;

	@MockitoBean
	KeycloakAdminClient keycloak;

	@Test
	void companySeesAndUpdatesItsDataButNotTheTaxNumber() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		String token = bearer(agency.subject());
		String taxNumber = jdbc.queryForObject("SELECT nif FROM organization WHERE id = ?", String.class, agency.organizationId());

		mvc.perform(get("/api/v1/organizations/current/company").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(agency.organizationId().toString()))
				.andExpect(jsonPath("$.type").value("AGENCY"))
				.andExpect(jsonPath("$.taxNumber").value(taxNumber))
				.andExpect(jsonPath("$.approval").value("PENDING"))
				.andExpect(jsonPath("$.iban").doesNotExist())
				.andExpect(jsonPath("$.ibanRequest").doesNotExist());

		Map<String, Object> body = companyData();
		body.put("taxNumber", "999999990");
		updateCompany(body, token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Empresa Atualizada"))
				.andExpect(jsonPath("$.email").value(body.get("email")))
				.andExpect(jsonPath("$.address").value("Rua Nova, 10"))
				.andExpect(jsonPath("$.postalCode").value("1000-100"))
				.andExpect(jsonPath("$.district").value("Lisboa"))
				.andExpect(jsonPath("$.municipality").value("Lisboa"))
				.andExpect(jsonPath("$.managerName").value("Gestora Nova"))
				.andExpect(jsonPath("$.managerPhone").value("+351912345678"))
				.andExpect(jsonPath("$.taxNumber").value(taxNumber));
		updateCompany(body, token).andExpect(status().isOk());

		Map<String, Object> invalid = new HashMap<>();
		invalid.put("email", "não-é-email");
		invalid.put("postalCode", "1000");
		updateCompany(invalid, token)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("invalid_request"))
				.andExpect(jsonPath("$.fields.name").value("Indique o nome da empresa."))
				.andExpect(jsonPath("$.fields.email").value("E-mail inválido."))
				.andExpect(jsonPath("$.fields.postalCode").value("Use o formato 1234-567."))
				.andExpect(jsonPath("$.fields.managerPhone").value("Indique o telefone."));

		Account other = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		String otherEmail = jdbc.queryForObject("SELECT email FROM organization WHERE id = ?", String.class, other.organizationId());
		Map<String, Object> taken = companyData();
		taken.put("email", otherEmail);
		updateCompany(taken, token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.email").value("Já existe uma conta com este e-mail."));
		assertThat(jdbc.queryForObject("SELECT name FROM organization WHERE id = ?", String.class, other.organizationId())).startsWith("Conta de teste");
	}

	@Test
	void onlyTheCompanyManagersReachTheCompanyData() throws Exception {
		String fleetDriver = bearer(account(OrganizationType.FLEET, Set.of(UserRole.FLEET_DRIVER), user -> {
		}).subject());
		mvc.perform(get("/api/v1/organizations/current/company").header(HttpHeaders.AUTHORIZATION, fleetDriver)).andExpect(status().isForbidden());
		updateCompany(companyData(), fleetDriver).andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/organizations/current/company")).andExpect(status().isUnauthorized());

		String blocked = bearer(account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER), user -> user.block("Pagamentos em atraso.")).subject());
		mvc.perform(get("/api/v1/organizations/current/company").header(HttpHeaders.AUTHORIZATION, blocked)).andExpect(status().isOk());
		updateCompany(companyData(), blocked)
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("account_blocked"));
	}

	@Test
	void newIbanIsCheckedAtOnceAndOnlyCountsAfterValidation() throws Exception {
		Account fleet = account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		UUID validatedProof = storedFile(fleet.userId());
		transactions.executeWithoutResult(status -> {
			Organization organization = organizations.findById(fleet.organizationId()).orElseThrow();
			organization.changeBankAccount(Iban.of(VALIDATED_IBAN), FileReference.of(validatedProof, "https://ficheiros.test/" + validatedProof + ".pdf"));
			organizations.save(organization);
		});
		String token = bearer(fleet.subject());

		requestIban(Map.of("iban", WRONG_CHECK_DIGITS_IBAN, "proofFileId", storedFile(fleet.userId())), token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.iban").value("IBAN inválido: confira as letras e os algarismos."));
		requestIban(Map.of("iban", VALIDATED_IBAN, "proofFileId", storedFile(fleet.userId())), token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.iban").value("Este IBAN já é o IBAN validado da conta."));
		requestIban(Map.of("iban", NEW_IBAN), token)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields.proofFileId").value("Anexe o comprovativo bancário."));
		UUID someoneElsesFile = storedFile(account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER), user -> {
		}).userId());
		requestIban(Map.of("iban", NEW_IBAN, "proofFileId", someoneElsesFile), token).andExpect(status().isNotFound());

		UUID proof = storedFile(fleet.userId());
		requestIban(Map.of("iban", NEW_IBAN, "proofFileId", proof), token)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.iban").value("PT•••• 7891"))
				.andExpect(jsonPath("$.proofSent").value(true));
		assertThat(jdbc.queryForObject("SELECT iban FROM organization WHERE id = ?", String.class, fleet.organizationId())).isEqualTo(VALIDATED_IBAN);
		assertThat(jdbc.queryForObject("SELECT proof_file_id FROM iban_request WHERE organization_id = ?", UUID.class, fleet.organizationId())).isEqualTo(proof);
		requestIban(Map.of("iban", NEW_IBAN, "proofFileId", storedFile(fleet.userId())), token)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Já há um pedido de alteração do IBAN por validar. Aguarde a decisão da Via Media."));

		mvc.perform(get("/api/v1/organizations/current/company").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$.iban").value("PT•••• 0154"))
				.andExpect(jsonPath("$.ibanRequest.status").value("PENDING"))
				.andExpect(jsonPath("$.ibanRequest.iban").value("PT•••• 7891"));

		String agency = bearer(account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN), user -> {
		}).subject());
		requestIban(Map.of("iban", NEW_IBAN, "proofFileId", proof), agency).andExpect(status().isForbidden());
	}

	@Test
	void companySendsItsDocumentsAndResendsTheRejectedOne() throws Exception {
		Account agency = account(OrganizationType.AGENCY, Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		String token = bearer(agency.subject());

		submitDocument(Map.of("kind", "COMPANY_CERTIFICATE", "frontFileId", storedFile(agency.userId())), token)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.ownerType").value("ORGANIZATION"))
				.andExpect(jsonPath("$.ownerId").value(agency.organizationId().toString()))
				.andExpect(jsonPath("$.status").value("UPLOADED"));
		submitDocument(Map.of("kind", "MANAGER_ID", "frontFileId", storedFile(agency.userId()), "backFileId", storedFile(agency.userId())), token)
				.andExpect(status().isCreated());
		submitDocument(Map.of("kind", "COMPANY_CERTIFICATE", "frontFileId", storedFile(agency.userId())), token)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Já enviou este documento e está à espera de validação."));
		submitDocument(Map.of("kind", "CITIZEN_CARD", "frontFileId", storedFile(agency.userId())), token)
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.kind").exists());

		UUID reviewer = agency.userId();
		transactions.executeWithoutResult(status -> documents.findAll().stream()
				.filter(document -> document.getOrganizationId().equals(agency.organizationId()))
				.filter(document -> document.getKind().name().equals("COMPANY_CERTIFICATE"))
				.forEach(document -> reject(document, reviewer)));

		mvc.perform(get("/api/v1/documents").param("ownerType", "ORGANIZATION").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[?(@.kind == 'COMPANY_CERTIFICATE')].status").value("REJECTED"))
				.andExpect(jsonPath("$[?(@.kind == 'COMPANY_CERTIFICATE')].reviewNote").value("A certidão está caducada."))
				.andExpect(jsonPath("$[?(@.kind == 'COMPANY_CERTIFICATE')].frontFileName").value("documento.pdf"))
				.andExpect(jsonPath("$[?(@.kind == 'MANAGER_ID')].status").value("UPLOADED"));
		submitDocument(Map.of("kind", "COMPANY_CERTIFICATE", "frontFileId", storedFile(agency.userId())), token)
				.andExpect(status().isCreated());
		mvc.perform(get("/api/v1/documents").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(jsonPath("$", hasSize(3)))
				.andExpect(jsonPath("$[0].kind").value("COMPANY_CERTIFICATE"))
				.andExpect(jsonPath("$[0].status").value("UPLOADED"));

		String otherCompany = bearer(account(OrganizationType.FLEET, Set.of(UserRole.FLEET_MANAGER), user -> {
		}).subject());
		mvc.perform(get("/api/v1/documents").param("ownerId", agency.organizationId().toString()).header(HttpHeaders.AUTHORIZATION, otherCompany))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
		String fleetDriver = bearer(account(OrganizationType.FLEET, Set.of(UserRole.FLEET_DRIVER), user -> {
		}).subject());
		mvc.perform(get("/api/v1/documents").header(HttpHeaders.AUTHORIZATION, fleetDriver)).andExpect(status().isForbidden());
		submitDocument(Map.of("kind", "COMPANY_CERTIFICATE", "frontFileId", UUID.randomUUID()), fleetDriver).andExpect(status().isForbidden());
	}

	@Test
	void twoSidedDocumentsStillNeedTheBack() throws Exception {
		Account independent = account(OrganizationType.INDEPENDENT, Set.of(UserRole.INDEPENDENT_DRIVER), user -> {
		});
		submitDocument(Map.of("kind", "CITIZEN_CARD", "frontFileId", storedFile(independent.userId())), bearer(independent.subject()))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.backFileId").value("Envie o verso do documento."));
		submitDocument(Map.of("kind", "COMPANY_CERTIFICATE", "frontFileId", storedFile(independent.userId())), bearer(independent.subject()))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.fields.kind").value("Este documento não é enviado por aqui."));
	}

	private static void reject(PlatformDocument document, UUID reviewer) {
		document.startVerification();
		document.reject(reviewer, "A certidão está caducada.");
	}

	private ResultActions updateCompany(Map<String, Object> body, String token) throws Exception {
		return mvc.perform(put("/api/v1/organizations/current/company").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(body)));
	}

	private ResultActions requestIban(Map<String, Object> body, String token) throws Exception {
		return mvc.perform(post("/api/v1/organizations/current/iban-requests").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(body)));
	}

	private ResultActions submitDocument(Map<String, Object> body, String token) throws Exception {
		return mvc.perform(post("/api/v1/documents").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(body)));
	}

	private Account account(OrganizationType type, Set<UserRole> roles, Consumer<User> state) {
		String subject = UUID.randomUUID().toString();
		return transactions.execute(status -> {
			Organization organization = organizations.saveAndFlush(Organization.register(type, "Conta de teste " + suffix(), TaxNumber.of(validTaxNumber("5")),
					EmailAddress.of("conta." + suffix() + "@exemplo.pt")));
			User user = new User(organization.getId(), "Responsável de teste", EmailAddress.of(subject + "@exemplo.pt"), roles);
			user.linkIdentity(subject);
			state.accept(user);
			users.saveAndFlush(user);
			return new Account(organization.getId(), user.getId(), subject);
		});
	}

	private UUID storedFile(UUID uploadedBy) {
		UUID id = UUID.randomUUID();
		jdbc.update("INSERT INTO stored_file (id, provider, bucket, object_key, url, visibility, original_name, content_type, size_bytes, sha256, uploaded_by, status) "
				+ "VALUES (?, 'CLOUDFLARE_R2', 'privado', ?, ?, 'PRIVATE', 'documento.pdf', 'application/pdf', 10, ?, ?, 'READY')", id, "testes/" + id + ".pdf",
				"https://ficheiros.test/" + id + ".pdf", "a".repeat(64), uploadedBy);
		return id;
	}

	private static Map<String, Object> companyData() {
		Map<String, Object> body = new HashMap<>();
		body.put("name", " Empresa Atualizada ");
		body.put("email", "empresa." + suffix() + "@exemplo.pt");
		body.put("address", "Rua Nova, 10");
		body.put("postalCode", "1000-100");
		body.put("district", "Lisboa");
		body.put("municipality", "Lisboa");
		body.put("managerName", "Gestora Nova");
		body.put("managerEmail", "gestora." + suffix() + "@exemplo.pt");
		body.put("managerPhone", "+351 912 345 678");
		return body;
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

	private record Account(UUID organizationId, UUID userId, String subject) {
	}

}

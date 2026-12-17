package com.br.backend.viamedia.storage;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.identity.enums.UserRole;
import com.br.backend.viamedia.storage.dto.FileDto;
import com.br.backend.viamedia.storage.dto.StoredFileDto;
import com.br.backend.viamedia.storage.enums.FileFormat;
import com.br.backend.viamedia.storage.enums.FileVisibility;
import com.br.backend.viamedia.storage.repository.StoredFileRepository;
import com.br.backend.viamedia.storage.s3.ObjectStorageClient;
import com.br.backend.viamedia.storage.s3.PresignedRequest;
import com.br.backend.viamedia.storage.s3.StorageUnavailableException;
import com.br.backend.viamedia.storage.service.FileConfirmationService;
import com.br.backend.viamedia.storage.service.FileStorageService;
import com.br.backend.viamedia.storage.service.ImageSanitizationService;
import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes do armazenamento de ficheiros (RNF-08): link assinado de envio só para formatos e tamanhos aceites, sempre
 * para o bucket privado e com limite de envios por concluir, com o ficheiro registado como pendente; confirmação do
 * conteúdo (em stream) e SHA-256 na primeira utilização, nunca dentro de uma transação; um ficheiro por partilhar só é
 * lido por quem o enviou e pela equipa da Via Media; ZIP com vários ficheiros; cópia de fotos sem metadados, recusando dimensões enormes; e a
 * consulta dos pendentes antigos para a limpeza. O armazenamento S3 é simulado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class FileStorageTests extends SecurityTestSupport {

	private static final byte[] PDF_CONTENT = "%PDF-1.7\nconteudo de teste".getBytes(StandardCharsets.US_ASCII);

	private static final String PRIVATE_BUCKET = "via-media-private";

	private static final String PUBLIC_BUCKET = "via-media-public";

	private static final int MAXIMUM_PENDING_UPLOADS = 3;

	private static final int PNG_HEADER_CHUNK_TYPE_OFFSET = 12;

	private static final int PNG_WIDTH_OFFSET = 16;

	private static final int PNG_HEADER_CHUNK_CHECKED_LENGTH = 17;

	@Autowired
	MockMvc mvc;

	@Autowired
	JsonMapper json;

	@Autowired
	FileStorageService fileStorage;

	@Autowired
	ImageSanitizationService sanitization;

	@Autowired
	StoredFileRepository files;

	@Autowired
	FileConfirmationService confirmation;

	@Autowired
	TransactionTemplate transactions;

	@MockitoBean
	ObjectStorageClient storage;

	@Test
	void signedUploadIsOnlyGivenForAcceptedFormatsAndSizes() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		UUID userId = users.findAuthenticatedBySubject(subject).orElseThrow().getId();
		when(storage.presignUpload(anyString(), anyString(), anyString(), anyLong(), any(Duration.class)))
				.thenReturn(new PresignedRequest("https://storage.test/upload", Map.of("content-type", "application/pdf"), Instant.now()));
		mvc.perform(post("/api/v1/files/uploads").contentType(MediaType.APPLICATION_JSON).content(slot("doc.pdf", "application/pdf", 100, null)))
				.andExpect(status().isUnauthorized());
		mvc.perform(post("/api/v1/files/uploads").header(HttpHeaders.AUTHORIZATION, bearer(subject)).contentType(MediaType.APPLICATION_JSON)
						.content(slot("programa.exe", "application/octet-stream", 100, null)))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Formato não aceite. Envie PDF, JPG, PNG ou HEIC."));
		mvc.perform(post("/api/v1/files/uploads").header(HttpHeaders.AUTHORIZATION, bearer(subject)).contentType(MediaType.APPLICATION_JSON)
						.content(slot("doc.pdf", "image/png", 100, null)))
				.andExpect(status().isUnprocessableContent());
		mvc.perform(post("/api/v1/files/uploads").header(HttpHeaders.AUTHORIZATION, bearer(subject)).contentType(MediaType.APPLICATION_JSON)
						.content(slot("doc.pdf", "application/pdf", 20L * 1024 * 1024 + 1, null)))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("O ficheiro excede o tamanho máximo de 20 MB."));
		mvc.perform(post("/api/v1/files/uploads").header(HttpHeaders.AUTHORIZATION, bearer(subject)).contentType(MediaType.APPLICATION_JSON)
						.content(slot("Foto.HEIC", "image/heif", 2048, null)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.objectKey").value(org.hamcrest.Matchers.matchesPattern("^" + userId + "/[0-9a-f-]{36}\\.heic$")))
				.andExpect(jsonPath("$.method").value("PUT"))
				.andExpect(jsonPath("$.url").value("https://storage.test/upload"))
				.andExpect(jsonPath("$.visibility").value("PRIVATE"))
				.andExpect(jsonPath("$.fileId").exists());
		verify(storage).presignUpload(eq(PRIVATE_BUCKET), anyString(), eq("image/heic"), eq(2048L), any(Duration.class));
	}

	@Test
	void uploadsAlwaysGoToThePrivateBucket() throws Exception {
		String subject = person(Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		givenUploadLinks();
		mvc.perform(post("/api/v1/files/uploads").header(HttpHeaders.AUTHORIZATION, bearer(subject)).contentType(MediaType.APPLICATION_JSON)
						.content(slot("logotipo.png", "image/png", 512, "PUBLIC")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.visibility").value("PRIVATE"));
		verify(storage).presignUpload(eq(PRIVATE_BUCKET), anyString(), eq("image/png"), eq(512L), any(Duration.class));
		verify(storage, never()).presignUpload(eq(PUBLIC_BUCKET), anyString(), anyString(), anyLong(), any(Duration.class));
	}

	@Test
	void pendingUploadsArePerPersonLimited() throws Exception {
		String busy = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		String other = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		givenUploadLinks();
		for (int upload = 0; upload < MAXIMUM_PENDING_UPLOADS; upload++) {
			requestSlot(busy, "doc.pdf", PDF_CONTENT.length);
		}
		mvc.perform(post("/api/v1/files/uploads").header(HttpHeaders.AUTHORIZATION, bearer(busy)).contentType(MediaType.APPLICATION_JSON)
						.content(slot("doc.pdf", "application/pdf", 100, null)))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("Tem demasiados envios por concluir. Envie os ficheiros que já pediu ou tente mais tarde."));
		requestSlot(other, "doc.pdf", PDF_CONTENT.length);
	}

	@Test
	void pendingFileIsConfirmedByContentOnFirstUse() throws Exception {
		String subject = person(Set.of(UserRole.INDEPENDENT_DRIVER), user -> {
		});
		givenUploadLinks();
		JsonNode slot = requestSlot(subject, "C:\\fakepath\\Cartão de Cidadão.pdf", PDF_CONTENT.length);
		String fileId = slot.get("fileId").asString();
		String objectKey = slot.get("objectKey").asString();
		mvc.perform(get("/api/v1/files/{id}", fileId).header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("O ficheiro ainda não foi enviado."));
		when(storage.size(PRIVATE_BUCKET, objectKey)).thenReturn(Optional.of((long) PDF_CONTENT.length));
		when(storage.open(PRIVATE_BUCKET, objectKey)).thenAnswer(invocation -> new ByteArrayInputStream(PDF_CONTENT));
		mvc.perform(get("/api/v1/files/{id}", fileId).header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("READY"))
				.andExpect(jsonPath("$.originalName").value("Cartão de Cidadão.pdf"))
				.andExpect(jsonPath("$.contentType").value("application/pdf"))
				.andExpect(jsonPath("$.sizeBytes").value(PDF_CONTENT.length))
				.andExpect(jsonPath("$.sha256").value(sha256(PDF_CONTENT)))
				.andExpect(jsonPath("$.visibility").value("PRIVATE"))
				.andExpect(jsonPath("$.publicUrl").doesNotExist());
		mvc.perform(get("/api/v1/files/{id}", fileId).header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isOk());
		verify(storage, times(1)).open(PRIVATE_BUCKET, objectKey);
		verify(storage, never()).read(anyString(), anyString());
	}

	@Test
	void confirmationRefusesToRunInsideADatabaseTransaction() throws Exception {
		String subject = person(Set.of(UserRole.INDEPENDENT_DRIVER), user -> {
		});
		givenUploadLinks();
		UUID fileId = UUID.fromString(requestSlot(subject, "doc.pdf", PDF_CONTENT.length).get("fileId").asString());
		assertThatThrownBy(() -> transactions.execute(status -> confirmation.ready(fileId)))
				.isInstanceOf(IllegalStateException.class);
		verify(storage, never()).size(anyString(), anyString());
		verify(storage, never()).delete(anyString(), anyString());
	}

	@Test
	void contentThatDoesNotMatchTheDeclaredFormatIsDiscarded() throws Exception {
		String subject = person(Set.of(UserRole.INDEPENDENT_DRIVER), user -> {
		});
		givenUploadLinks();
		byte[] disguised = "MZ executavel".getBytes(StandardCharsets.US_ASCII);
		JsonNode slot = requestSlot(subject, "doc.pdf", disguised.length);
		String fileId = slot.get("fileId").asString();
		String objectKey = slot.get("objectKey").asString();
		when(storage.size(PRIVATE_BUCKET, objectKey)).thenReturn(Optional.of((long) disguised.length));
		when(storage.open(PRIVATE_BUCKET, objectKey)).thenAnswer(invocation -> new ByteArrayInputStream(disguised));
		mvc.perform(get("/api/v1/files/{id}/download-url", fileId).header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.detail").value("O conteúdo do ficheiro não corresponde ao formato PDF."));
		verify(storage).delete(PRIVATE_BUCKET, objectKey);
		mvc.perform(get("/api/v1/files/{id}", fileId).header(HttpHeaders.AUTHORIZATION, bearer(subject)))
				.andExpect(status().isNotFound());
	}

	@Test
	void pendingFileOfAnotherPersonIsNotFound() throws Exception {
		String owner = person(Set.of(UserRole.INDEPENDENT_DRIVER), user -> {
		});
		String stranger = person(Set.of(UserRole.INDEPENDENT_DRIVER), user -> {
		});
		givenUploadLinks();
		String fileId = requestSlot(owner, "doc.pdf", PDF_CONTENT.length).get("fileId").asString();
		mvc.perform(get("/api/v1/files/{id}", fileId).header(HttpHeaders.AUTHORIZATION, bearer(stranger)))
				.andExpect(status().isNotFound());
		verify(storage, never()).size(anyString(), anyString());
	}

	@Test
	void stalePendingFilesAreListedForCleanup() {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		UUID userId = users.findAuthenticatedBySubject(subject).orElseThrow().getId();
		UUID pending = fileStorage.reserve(fileStorage.newObjectKey(userId, FileFormat.PDF), FileVisibility.PRIVATE, "a.pdf", FileFormat.PDF, 10, userId);
		UUID ready = storedPdf(subject, "b.pdf");
		assertThat(files.findPendingCreatedBefore(Instant.now().plusSeconds(1), 1000)).extracting(StoredFileDto::getId)
				.contains(pending)
				.doesNotContain(ready);
		assertThat(files.findPendingCreatedBefore(Instant.now().minusSeconds(3600), 1000)).extracting(StoredFileDto::getId)
				.doesNotContain(pending);
	}

	@Test
	void unsharedFileIsReadOnlyByItsUploaderAndThePlatformTeam() throws Exception {
		String owner = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		String stranger = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		String operations = person(Set.of(UserRole.PLATFORM_OPS), user -> {
		});
		UUID fileId = storedPdf(owner, "certidao.pdf");
		when(storage.presignDownload(anyString(), anyString(), eq("certidao.pdf"), any(Duration.class)))
				.thenReturn(new PresignedRequest("https://storage.test/download", Map.of(), Instant.now()));
		mvc.perform(get("/api/v1/files/{id}/download-url", fileId).header(HttpHeaders.AUTHORIZATION, bearer(owner)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.url").value("https://storage.test/download"));
		mvc.perform(get("/api/v1/files/{id}/download-url", fileId).header(HttpHeaders.AUTHORIZATION, bearer(stranger)))
				.andExpect(status().isNotFound());
		mvc.perform(get("/api/v1/files/{id}", fileId).header(HttpHeaders.AUTHORIZATION, bearer(operations, withSecondFactor())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.originalName").value("certidao.pdf"));
		mvc.perform(get("/api/v1/files/{id}", fileId).header(HttpHeaders.AUTHORIZATION, bearer(operations)))
				.andExpect(status().isForbidden());
	}

	@Test
	void severalFilesAreDownloadedInOneZipWithUniqueNames() throws Exception {
		String owner = person(Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		String stranger = person(Set.of(UserRole.AGENCY_ADMIN), user -> {
		});
		UUID first = storedPdf(owner, "recibo.pdf");
		UUID second = storedPdf(owner, "recibo.pdf");
		UUID foreign = storedPdf(stranger, "outro.pdf");
		when(storage.open(anyString(), anyString())).thenAnswer(invocation -> new ByteArrayInputStream(PDF_CONTENT));
		MvcResult started = mvc.perform(get("/api/v1/files/archive").header(HttpHeaders.AUTHORIZATION, bearer(owner))
						.param("ids", first + "," + second).param("name", "Recibos março"))
				.andExpect(request().asyncStarted())
				.andReturn();
		MvcResult zip = mvc.perform(asyncDispatch(started))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/zip"))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.containsString("Recibos")))
				.andReturn();
		assertThat(entries(zip.getResponse().getContentAsByteArray())).containsExactly("recibo.pdf", "recibo (2).pdf");
		mvc.perform(get("/api/v1/files/archive").header(HttpHeaders.AUTHORIZATION, bearer(owner)).param("ids", first + "," + foreign))
				.andExpect(status().isUnprocessableContent());
	}

	@Test
	void unavailableStorageAnswersWithStableCode() throws Exception {
		String subject = person(Set.of(UserRole.FLEET_MANAGER), user -> {
		});
		when(storage.presignUpload(anyString(), anyString(), anyString(), anyLong(), any(Duration.class)))
				.thenThrow(new StorageUnavailableException("O armazenamento de ficheiros não respondeu."));
		mvc.perform(post("/api/v1/files/uploads").header(HttpHeaders.AUTHORIZATION, bearer(subject)).contentType(MediaType.APPLICATION_JSON)
						.content(slot("doc.pdf", "application/pdf", 100, null)))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.code").value("storage_unavailable"));
	}

	@Test
	void photoCopyForTheBrandHasNoPersonalMetadata() throws Exception {
		String installer = person(Set.of(UserRole.INSTALLER), user -> {
		});
		UUID installerId = users.findAuthenticatedBySubject(installer).orElseThrow().getId();
		byte[] photo = jpegWithExif("GPS 38.7223 -9.1393 iPhone");
		String objectKey = fileStorage.newObjectKey(installerId, FileFormat.JPEG);
		UUID original = fileStorage.register(objectKey, FileVisibility.PRIVATE, "frente.jpg", FileFormat.JPEG, photo, installerId);
		when(storage.read(PRIVATE_BUCKET, objectKey)).thenReturn(photo);
		FileDto copy = sanitization.metadataFreeCopy(original, installerId);
		ArgumentCaptor<byte[]> written = ArgumentCaptor.forClass(byte[].class);
		verify(storage).write(eq(PRIVATE_BUCKET), anyString(), written.capture(), eq("image/jpeg"));
		String cleanBytes = new String(written.getValue(), StandardCharsets.ISO_8859_1);
		assertThat(cleanBytes).doesNotContain("Exif").doesNotContain("GPS 38.7223");
		assertThat(ImageIO.read(new ByteArrayInputStream(written.getValue())).getWidth()).isEqualTo(16);
		assertThat(copy.id()).isNotEqualTo(original);
		assertThat(copy.originalName()).isEqualTo("frente.jpg");
		assertThat(copy.sha256()).isEqualTo(sha256(written.getValue()));
		UUID heic = fileStorage.register(fileStorage.newObjectKey(installerId, FileFormat.HEIC), FileVisibility.PRIVATE, "foto.heic", FileFormat.HEIC,
				PDF_CONTENT, installerId);
		assertThatThrownBy(() -> sanitization.metadataFreeCopy(heic, installerId))
				.isInstanceOf(DomainRuleViolationException.class)
				.hasMessage("Só é possível gerar cópias sem metadados de imagens JPG ou PNG.");
	}

	@Test
	void imageWithHugeDimensionsIsRefusedBeforeDecoding() throws Exception {
		String installer = person(Set.of(UserRole.INSTALLER), user -> {
		});
		UUID installerId = users.findAuthenticatedBySubject(installer).orElseThrow().getId();
		byte[] bomb = pngDeclaring(10_000, 10_000);
		String objectKey = fileStorage.newObjectKey(installerId, FileFormat.PNG);
		UUID original = fileStorage.register(objectKey, FileVisibility.PRIVATE, "enorme.png", FileFormat.PNG, bomb, installerId);
		when(storage.read(PRIVATE_BUCKET, objectKey)).thenReturn(bomb);
		assertThatThrownBy(() -> sanitization.metadataFreeCopy(original, installerId))
				.isInstanceOf(DomainRuleViolationException.class)
				.hasMessage("A imagem é demasiado grande: o máximo é de 40 megapíxeis.");
		verify(storage, never()).write(anyString(), anyString(), any(byte[].class), anyString());
	}

	private UUID storedPdf(String subject, String name) {
		UUID userId = users.findAuthenticatedBySubject(subject).orElseThrow().getId();
		return fileStorage.register(fileStorage.newObjectKey(userId, FileFormat.PDF), FileVisibility.PRIVATE, name, FileFormat.PDF, PDF_CONTENT, userId);
	}

	private String slot(String fileName, String contentType, long sizeBytes, String visibility) {
		Map<String, Object> body = new java.util.HashMap<>(Map.of("fileName", fileName, "contentType", contentType, "sizeBytes", sizeBytes));
		Optional.ofNullable(visibility).ifPresent(value -> body.put("visibility", value));
		return json.writeValueAsString(body);
	}

	private void givenUploadLinks() {
		when(storage.presignUpload(anyString(), anyString(), anyString(), anyLong(), any(Duration.class)))
				.thenReturn(new PresignedRequest("https://storage.test/upload", Map.of(), Instant.now()));
	}

	private JsonNode requestSlot(String subject, String fileName, long sizeBytes) throws Exception {
		MvcResult result = mvc.perform(post("/api/v1/files/uploads").header(HttpHeaders.AUTHORIZATION, bearer(subject))
						.contentType(MediaType.APPLICATION_JSON).content(slot(fileName, "application/pdf", sizeBytes, null)))
				.andExpect(status().isOk())
				.andReturn();
		return json.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
	}

	private static List<String> entries(byte[] archive) throws IOException {
		List<String> names = new ArrayList<>();
		try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(archive))) {
			for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
				assertThat(zip.readAllBytes()).isEqualTo(PDF_CONTENT);
				names.add(entry.getName());
			}
		}
		return names;
	}

	private static byte[] jpegWithExif(String secret) throws IOException {
		ByteArrayOutputStream plain = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(16, 12, BufferedImage.TYPE_INT_RGB), "jpg", plain);
		byte[] jpeg = plain.toByteArray();
		byte[] payload = ("Exif\0\0" + secret).getBytes(StandardCharsets.ISO_8859_1);
		int segmentLength = payload.length + 2;
		ByteArrayOutputStream withExif = new ByteArrayOutputStream();
		withExif.write(jpeg, 0, 2);
		withExif.write(new byte[] { (byte) 0xFF, (byte) 0xE1, (byte) (segmentLength >> 8), (byte) segmentLength });
		withExif.write(payload);
		withExif.write(jpeg, 2, jpeg.length - 2);
		return withExif.toByteArray();
	}

	private static byte[] pngDeclaring(int width, int height) throws IOException {
		ByteArrayOutputStream plain = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", plain);
		byte[] png = plain.toByteArray();
		ByteBuffer header = ByteBuffer.wrap(png);
		header.putInt(PNG_WIDTH_OFFSET, width);
		header.putInt(PNG_WIDTH_OFFSET + Integer.BYTES, height);
		CRC32 checksum = new CRC32();
		checksum.update(png, PNG_HEADER_CHUNK_TYPE_OFFSET, PNG_HEADER_CHUNK_CHECKED_LENGTH);
		header.putInt(PNG_HEADER_CHUNK_TYPE_OFFSET + PNG_HEADER_CHUNK_CHECKED_LENGTH, (int) checksum.getValue());
		return png;
	}

	private static String sha256(byte[] content) throws Exception {
		return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
	}

}

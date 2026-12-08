package com.br.backend.viamedia.storage.controller;

import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.dto.DownloadUrlDto;
import com.br.backend.viamedia.storage.dto.FileDto;
import com.br.backend.viamedia.storage.dto.StoredFileDto;
import com.br.backend.viamedia.storage.dto.UploadSlotDto;
import com.br.backend.viamedia.storage.dto.UploadSlotRequest;
import com.br.backend.viamedia.storage.service.FileAccessService;
import com.br.backend.viamedia.storage.service.FileUploadService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Ficheiros: pedir o link assinado de envio (o ficheiro fica registado como pendente), consultar, obter o link de
 * leitura e transferir vários num ZIP. Quem envia é sempre a pessoa da sessão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Validated
@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class FileController {

	private static final String DEFAULT_ARCHIVE_NAME = "ficheiros";

	private static final String ARCHIVE_EXTENSION = ".zip";

	private static final MediaType ZIP = MediaType.parseMediaType("application/zip");

	private final FileUploadService uploads;

	private final FileAccessService access;

	@PostMapping("/uploads")
	public UploadSlotDto requestUpload(@Valid @RequestBody UploadSlotRequest request, @AuthenticationPrincipal AuthenticatedUser principal) {
		return uploads.requestSlot(request, principal);
	}

	@GetMapping("/{id}")
	public FileDto describe(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		return access.describe(id, principal);
	}

	@GetMapping("/{id}/download-url")
	public DownloadUrlDto downloadUrl(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser principal) {
		return access.downloadUrl(id, principal);
	}

	@GetMapping("/archive")
	public ResponseEntity<StreamingResponseBody> archive(
			@RequestParam @NotEmpty List<UUID> ids,
			@RequestParam(defaultValue = DEFAULT_ARCHIVE_NAME) @Size(max = 100) @Pattern(regexp = "^[\\p{L}\\p{N} ._-]+$") String name,
			@AuthenticationPrincipal AuthenticatedUser principal) {
		List<StoredFileDto> archived = access.readableForArchive(ids, principal);
		ContentDisposition disposition = ContentDisposition.attachment().filename(name + ARCHIVE_EXTENSION, StandardCharsets.UTF_8).build();
		return ResponseEntity.ok()
				.contentType(ZIP)
				.header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
				.body(output -> access.writeArchive(archived, output));
	}

}

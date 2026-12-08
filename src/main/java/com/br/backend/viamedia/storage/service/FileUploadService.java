package com.br.backend.viamedia.storage.service;

import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import com.br.backend.viamedia.storage.config.StorageProperties;
import com.br.backend.viamedia.storage.dto.UploadSlotDto;
import com.br.backend.viamedia.storage.dto.UploadSlotRequest;
import com.br.backend.viamedia.storage.enums.FileFormat;
import com.br.backend.viamedia.storage.enums.FileVisibility;
import com.br.backend.viamedia.storage.s3.ObjectStorageClient;
import com.br.backend.viamedia.storage.s3.PresignedRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Envio de ficheiros em dois passos, sem o ficheiro passar pela API: o cliente pede o link assinado (formato e
 * tamanho conferidos), e a API regista logo o ficheiro como pendente e devolve o id; depois o cliente envia o
 * ficheiro diretamente para o armazenamento. A confirmação do conteúdo é feita na primeira utilização
 * ({@link FileConfirmationService}).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Service
@RequiredArgsConstructor
public class FileUploadService {

	private static final String UPLOAD_METHOD = "PUT";

	private static final Pattern PATH_SEPARATORS = Pattern.compile(".*[/\\\\]");

	private final StorageProperties properties;

	private final ObjectStorageClient storage;

	private final FileStorageService fileStorage;

	public UploadSlotDto requestSlot(UploadSlotRequest request, AuthenticatedUser uploader) {
		FileFormat format = FileFormat.declared(request.fileName(), request.contentType());
		FileVisibility visibility = Optional.ofNullable(request.visibility()).orElse(FileVisibility.PRIVATE);
		fileStorage.requireAllowedVisibility(format, visibility);
		fileStorage.requireWithinLimit(request.sizeBytes());
		String bucket = fileStorage.bucketFor(visibility);
		String objectKey = fileStorage.newObjectKey(uploader.id(), format);
		PresignedRequest upload = storage.presignUpload(bucket, objectKey, format.getContentType(), request.sizeBytes(),
				properties.uploadUrlLifespan());
		UUID fileId = fileStorage.reserve(objectKey, visibility, originalName(request.fileName()), format, request.sizeBytes(), uploader.id());
		return new UploadSlotDto(fileId, objectKey, visibility, UPLOAD_METHOD, upload.url(), upload.headers(), upload.expiresAt());
	}

	private static String originalName(String fileName) {
		return PATH_SEPARATORS.matcher(fileName.strip()).replaceFirst("");
	}

}

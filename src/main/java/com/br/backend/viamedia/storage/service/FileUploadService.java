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

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Envio de ficheiros em dois passos, sem o ficheiro passar pela API: o cliente pede o link assinado (formato e
 * tamanho conferidos), e a API regista logo o ficheiro como pendente e devolve o id; depois o cliente envia o
 * ficheiro diretamente para o armazenamento. O envio vai sempre para o bucket privado, porque o conteúdo só é
 * confirmado na primeira utilização ({@link FileConfirmationService}); cada pessoa tem um limite de envios por
 * concluir.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Service
@RequiredArgsConstructor
public class FileUploadService {

	private static final String UPLOAD_METHOD = "PUT";

	private static final FileVisibility UPLOAD_VISIBILITY = FileVisibility.PRIVATE;

	private static final Pattern PATH_SEPARATORS = Pattern.compile(".*[/\\\\]");

	private final StorageProperties properties;

	private final ObjectStorageClient storage;

	private final FileStorageService fileStorage;

	public UploadSlotDto requestSlot(UploadSlotRequest request, AuthenticatedUser uploader) {
		FileFormat format = FileFormat.declared(request.fileName(), request.contentType());
		fileStorage.requireWithinLimit(request.sizeBytes());
		fileStorage.requireRoomForPendingUploads(uploader.id());
		String bucket = fileStorage.bucketFor(UPLOAD_VISIBILITY);
		String objectKey = fileStorage.newObjectKey(uploader.id(), format);
		PresignedRequest upload = storage.presignUpload(bucket, objectKey, format.getContentType(), request.sizeBytes(),
				properties.uploadUrlLifespan());
		UUID fileId = fileStorage.reserve(objectKey, UPLOAD_VISIBILITY, originalName(request.fileName()), format, request.sizeBytes(), uploader.id());
		return new UploadSlotDto(fileId, objectKey, UPLOAD_VISIBILITY, UPLOAD_METHOD, upload.url(), upload.headers(), upload.expiresAt());
	}

	private static String originalName(String fileName) {
		return PATH_SEPARATORS.matcher(fileName.strip()).replaceFirst("");
	}

}

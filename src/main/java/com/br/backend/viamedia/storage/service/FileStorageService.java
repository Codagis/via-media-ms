package com.br.backend.viamedia.storage.service;

import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.entity.UuidV7;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import com.br.backend.viamedia.storage.config.StorageProperties;
import com.br.backend.viamedia.storage.dto.FileDto;
import com.br.backend.viamedia.storage.dto.StoredFileDto;
import com.br.backend.viamedia.storage.entity.StoredFile;
import com.br.backend.viamedia.storage.enums.FileFormat;
import com.br.backend.viamedia.storage.enums.FileVisibility;
import com.br.backend.viamedia.storage.repository.StoredFileRepository;
import com.br.backend.viamedia.storage.s3.ObjectStorageClient;
import com.br.backend.viamedia.storage.s3.StorageUnavailableException;
import com.br.backend.viamedia.storage.vo.FileMetadata;
import com.br.backend.viamedia.storage.vo.StorageLocation;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

/**
 * Regras comuns aos ficheiros guardados: em que bucket fica cada visibilidade, como se formam a chave e o link de
 * cada objeto, o tamanho máximo e o registo em {@code stored_file} (pendente, quando o cliente vai enviar, ou
 * pronto, quando é a própria API a gravar). Gravar no armazenamento acontece sempre fora da transação; se o
 * registo falhar depois de gravado o objeto, o objeto é apagado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Service
@RequiredArgsConstructor
public class FileStorageService {

	private static final Logger LOGGER = LoggerFactory.getLogger(FileStorageService.class);

	private static final String DIGEST_ALGORITHM = "SHA-256";

	private static final long BYTES_PER_MEGABYTE = 1024L * 1024L;

	private final StorageProperties properties;

	private final ObjectStorageClient storage;

	private final StoredFileRepository files;

	private final TransactionTemplate transactions;

	public String bucketFor(FileVisibility visibility) {
		requireConfigured();
		if (visibility.isPubliclyReadable()) {
			DomainGuard.require(properties.publicBucketConfigured(), "O armazenamento público não está configurado.");
			return properties.publicBucket();
		}
		return properties.privateBucket();
	}

	public String newObjectKey(UUID uploaderId, FileFormat format) {
		return uploaderId + "/" + UuidV7.next() + "." + format.getExtension();
	}

	public void requireWithinLimit(long sizeBytes) {
		DomainGuard.require(sizeBytes > 0, "O ficheiro está vazio.");
		DomainGuard.require(sizeBytes <= properties.maximumFileSize().toBytes(),
				"O ficheiro excede o tamanho máximo de " + properties.maximumFileSize().toBytes() / BYTES_PER_MEGABYTE + " MB.");
	}

	public void requireRoomForPendingUploads(UUID uploaderId) {
		Instant windowStart = Instant.now().minus(properties.pendingUploadWindow());
		long pendingUploads = files.countPendingUploadedSince(uploaderId, windowStart);
		DomainGuard.require(pendingUploads < properties.maximumPendingUploads(),
				"Tem demasiados envios por concluir. Envie os ficheiros que já pediu ou tente mais tarde.");
	}

	public UUID reserve(String objectKey, FileVisibility visibility, String originalName, FileFormat format, long declaredSizeBytes, UUID uploaderId) {
		StorageLocation location = locationOf(objectKey, visibility);
		FileMetadata declared = FileMetadata.declared(originalName, format.getContentType(), declaredSizeBytes);
		return transactions.execute(status -> files.save(StoredFile.pending(location, declared, uploaderId)).getId());
	}

	public UUID register(String objectKey, FileVisibility visibility, String originalName, FileFormat format, byte[] content, UUID uploaderId) {
		StorageLocation location = locationOf(objectKey, visibility);
		FileMetadata metadata = new FileMetadata(originalName, format.getContentType(), (long) content.length, digestOf(content));
		return transactions.execute(status -> files.save(new StoredFile(location, metadata, uploaderId)).getId());
	}

	public void markReady(UUID fileId, long sizeBytes, Sha256Digest digest) {
		transactions.executeWithoutResult(status -> files.findById(fileId)
				.filter(file -> !file.isReady())
				.ifPresent(file -> file.confirm(sizeBytes, digest)));
	}

	public void forget(UUID fileId) {
		transactions.executeWithoutResult(status -> files.deleteById(fileId));
	}

	public UUID store(byte[] content, FileFormat format, String originalName, FileVisibility visibility, UUID uploaderId) {
		String bucket = bucketFor(visibility);
		String objectKey = newObjectKey(uploaderId, format);
		storage.write(bucket, objectKey, content, format.getContentType());
		try {
			return register(objectKey, visibility, originalName, format, content, uploaderId);
		}
		catch (RuntimeException exception) {
			discard(bucket, objectKey);
			throw exception;
		}
	}

	public StoredFileDto details(UUID fileId) {
		return files.findDetails(fileId).orElseThrow(FileStorageService::notFound);
	}

	public FileDto describe(UUID fileId) {
		return FileDto.of(details(fileId));
	}

	public void discard(String bucket, String objectKey) {
		try {
			storage.delete(bucket, objectKey);
		}
		catch (StorageUnavailableException exception) {
			LOGGER.error("Objeto órfão no armazenamento: {}/{}", bucket, objectKey, exception);
		}
	}

	public static ResourceNotFoundException notFound() {
		return new ResourceNotFoundException("Ficheiro não encontrado.");
	}

	private StorageLocation locationOf(String objectKey, FileVisibility visibility) {
		String bucket = bucketFor(visibility);
		return new StorageLocation(properties.provider(), bucket, objectKey, urlOf(visibility, bucket, objectKey), visibility);
	}

	private void requireConfigured() {
		Optional.of(properties).filter(StorageProperties::configured)
				.orElseThrow(() -> new StorageUnavailableException("O armazenamento de ficheiros não está configurado."));
	}

	private String urlOf(FileVisibility visibility, String bucket, String objectKey) {
		if (visibility.isPubliclyReadable()) {
			return properties.publicUrl(objectKey);
		}
		return properties.canonicalUrl(bucket, objectKey);
	}

	public static MessageDigest newDigester() {
		try {
			return MessageDigest.getInstance(DIGEST_ALGORITHM);
		}
		catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException(exception);
		}
	}

	public static Sha256Digest digestOf(MessageDigest digester) {
		return Sha256Digest.of(HexFormat.of().formatHex(digester.digest()));
	}

	private static Sha256Digest digestOf(byte[] content) {
		MessageDigest digester = newDigester();
		digester.update(content);
		return digestOf(digester);
	}

}

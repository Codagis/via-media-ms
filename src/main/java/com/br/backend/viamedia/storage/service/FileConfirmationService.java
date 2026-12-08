package com.br.backend.viamedia.storage.service;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.storage.config.StorageProperties;
import com.br.backend.viamedia.storage.dto.StoredFileDto;
import com.br.backend.viamedia.storage.enums.FileFormat;
import com.br.backend.viamedia.storage.enums.StoredFileStatus;
import com.br.backend.viamedia.storage.s3.ObjectStorageClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Confirma um ficheiro pendente na primeira vez que é usado: o objeto tem de existir no armazenamento, ter um
 * tamanho aceite e o conteúdo tem de ser do formato declarado. Confirmado, calcula o SHA-256 e passa a pronto.
 * Inválido, o objeto e o registo são apagados. As telas que recebem o id de um ficheiro verificam primeiro o
 * próprio acesso e depois chamam {@link #ready(UUID)}; nunca usam um ficheiro pendente.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Service
@RequiredArgsConstructor
public class FileConfirmationService {

	private final StorageProperties properties;

	private final ObjectStorageClient storage;

	private final FileStorageService fileStorage;

	public StoredFileDto ready(UUID fileId) {
		StoredFileDto file = fileStorage.details(fileId);
		if (file.getStatus() == StoredFileStatus.READY) {
			return file;
		}
		confirm(file);
		return fileStorage.details(fileId);
	}

	private void confirm(StoredFileDto file) {
		long sizeBytes = storage.size(file.getBucket(), file.getObjectKey())
				.orElseThrow(() -> new ResourceConflictException("O ficheiro ainda não foi enviado."));
		rejectUnless(sizeBytes > 0 && sizeBytes <= properties.maximumFileSize().toBytes(), file, "O ficheiro está vazio ou excede o tamanho máximo.");
		FileFormat declared = FileFormat.byExtension(file.getObjectKey()).orElseThrow(() -> new DomainRuleViolationException(FileFormat.unsupportedMessage()));
		byte[] content = storage.read(file.getBucket(), file.getObjectKey());
		rejectUnless(FileFormat.detect(content).filter(declared::equals).isPresent(), file,
				"O conteúdo do ficheiro não corresponde ao formato " + declared.getLabel() + ".");
		fileStorage.markReady(file.getId(), content);
	}

	private void rejectUnless(boolean valid, StoredFileDto file, String message) {
		if (valid) {
			return;
		}
		fileStorage.discard(file.getBucket(), file.getObjectKey());
		fileStorage.forget(file.getId());
		throw new DomainRuleViolationException(message);
	}

}

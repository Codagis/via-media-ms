package com.br.backend.viamedia.storage.service;

import com.br.backend.viamedia.commons.exception.DomainRuleViolationException;
import com.br.backend.viamedia.commons.exception.ResourceConflictException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.storage.config.StorageProperties;
import com.br.backend.viamedia.storage.dto.StoredFileDto;
import com.br.backend.viamedia.storage.enums.FileFormat;
import com.br.backend.viamedia.storage.enums.StoredFileStatus;
import com.br.backend.viamedia.storage.s3.ObjectStorageClient;
import com.br.backend.viamedia.storage.s3.StorageUnavailableException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.UUID;

/**
 * Confirma um ficheiro pendente na primeira vez que é usado: o objeto tem de existir no armazenamento, ter um
 * tamanho aceite e o conteúdo tem de ser do formato declarado. O conteúdo é lido em stream (só o início fica em
 * memória, para reconhecer o formato) e o SHA-256 é calculado à medida; confirmado, o ficheiro passa a pronto.
 * Inválido, o objeto e o registo são apagados. Como lê do armazenamento e pode apagar o objeto, só pode ser
 * chamado fora de uma transação de banco: dentro de uma, a remoção do registo seria desfeita e o registo ficaria a
 * apontar para um objeto apagado. As telas que recebem o id de um ficheiro verificam primeiro o próprio acesso e
 * depois chamam {@link #ready(UUID)}, antes de abrirem a transação que grava; nunca usam um ficheiro pendente.
 * {@link #readyReference(UUID, UUID)} faz as duas coisas para um ficheiro que a própria pessoa enviou (o de outra
 * pessoa responde como inexistente) e devolve a referência a gravar.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Service
@RequiredArgsConstructor
public class FileConfirmationService {

	private static final int SIGNATURE_BYTES = 16;

	private final StorageProperties properties;

	private final ObjectStorageClient storage;

	private final FileStorageService fileStorage;

	public FileReference readyReference(UUID fileId, UUID uploaderId) {
		StoredFileDto owned = fileStorage.details(fileId);
		if (!uploaderId.equals(owned.getUploadedBy())) {
			throw new ResourceNotFoundException("Ficheiro não encontrado.");
		}
		StoredFileDto file = ready(fileId);
		return FileReference.of(file.getId(), file.getUrl());
	}

	public StoredFileDto ready(UUID fileId) {
		requireNoTransaction();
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
		MessageDigest digester = FileStorageService.newDigester();
		rejectUnless(contentMatches(file, declared, digester), file, "O conteúdo do ficheiro não corresponde ao formato " + declared.getLabel() + ".");
		fileStorage.markReady(file.getId(), sizeBytes, FileStorageService.digestOf(digester));
	}

	private boolean contentMatches(StoredFileDto file, FileFormat declared, MessageDigest digester) {
		try (InputStream content = new DigestInputStream(storage.open(file.getBucket(), file.getObjectKey()), digester)) {
			boolean signatureMatches = FileFormat.detect(content.readNBytes(SIGNATURE_BYTES)).filter(declared::equals).isPresent();
			if (!signatureMatches) {
				return false;
			}
			content.transferTo(OutputStream.nullOutputStream());
			return true;
		}
		catch (IOException exception) {
			throw new StorageUnavailableException("Não foi possível ler o ficheiro no armazenamento.", exception);
		}
	}

	private void rejectUnless(boolean valid, StoredFileDto file, String message) {
		if (valid) {
			return;
		}
		fileStorage.discard(file.getBucket(), file.getObjectKey());
		fileStorage.forget(file.getId());
		throw new DomainRuleViolationException(message);
	}

	private static void requireNoTransaction() {
		if (TransactionSynchronizationManager.isActualTransactionActive()) {
			throw new IllegalStateException("A confirmação de ficheiros lê e apaga objetos no armazenamento: chame-a fora de uma transação.");
		}
	}

}

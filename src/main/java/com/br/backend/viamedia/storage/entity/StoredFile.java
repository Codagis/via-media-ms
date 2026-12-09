package com.br.backend.viamedia.storage.entity;

import com.br.backend.viamedia.commons.entity.CreatedEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import com.br.backend.viamedia.storage.enums.StoredFileStatus;
import com.br.backend.viamedia.storage.vo.FileMetadata;
import com.br.backend.viamedia.storage.vo.StorageLocation;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Registo de um ficheiro enviado para o armazenamento na nuvem (Cloudflare R2 ou Google Cloud Storage).
 * É a fonte de verdade sobre onde o objeto está e o que contém; as outras entidades guardam apenas um
 * {@link FileReference} (id e link) para ele. Um ficheiro enviado pelo cliente nasce pendente, quando se pede o
 * link de envio, e passa a pronto quando a API confirma o objeto (tamanho real e SHA-256); só os prontos se usam.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
		name = "stored_file",
		uniqueConstraints = @UniqueConstraint(name = "uq_stored_file_object", columnNames = { "provider", "bucket", "object_key" }),
		indexes = {
				@Index(name = "ix_stored_file_sha256", columnList = "sha256"),
				@Index(name = "ix_stored_file_uploaded_by", columnList = "uploaded_by"),
				@Index(name = "ix_stored_file_pending", columnList = "created_at")
		})
public class StoredFile extends CreatedEntity {

	@Embedded
	private StorageLocation location;

	@Embedded
	private FileMetadata metadata;

	@Column(name = "uploaded_by")
	private UUID uploadedBy;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private StoredFileStatus status;

	public StoredFile(StorageLocation location, FileMetadata metadata, UUID uploadedBy) {
		this(location, metadata, uploadedBy, StoredFileStatus.READY);
		DomainGuard.require(metadata.hasDigest(), "O hash do ficheiro é obrigatório.");
	}

	private StoredFile(StorageLocation location, FileMetadata metadata, UUID uploadedBy, StoredFileStatus status) {
		this.location = DomainGuard.notNull(location, "A localização do ficheiro");
		this.metadata = DomainGuard.notNull(metadata, "Os metadados do ficheiro");
		this.uploadedBy = uploadedBy;
		this.status = status;
	}

	public static StoredFile pending(StorageLocation location, FileMetadata declared, UUID uploadedBy) {
		return new StoredFile(location, declared, DomainGuard.notNull(uploadedBy, "Quem envia"), StoredFileStatus.PENDING);
	}

	public void confirm(long actualSizeBytes, Sha256Digest digest) {
		this.status = status.transitionTo(StoredFileStatus.READY);
		this.metadata = metadata.confirmed(actualSizeBytes, digest);
	}

	public boolean isReady() {
		return status == StoredFileStatus.READY;
	}

	public FileReference reference() {
		return FileReference.of(getId(), location.url());
	}

}

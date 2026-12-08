package com.br.backend.viamedia.storage.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

/**
 * Metadados de um ficheiro enviado: nome original, tipo MIME, tamanho em bytes e resumo SHA-256 do
 * conteúdo, usado para detetar duplicados e provar integridade. Enquanto o ficheiro está pendente (link de
 * envio pedido, ainda não confirmado), o tamanho é o declarado e o resumo ainda não existe.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record FileMetadata(
		@Column(name = "original_name", length = 255) String originalName,
		@Column(name = "content_type", length = 127) String contentType,
		@Column(name = "size_bytes") Long sizeBytes,
		@Embedded @AttributeOverride(name = "value", column = @Column(name = "sha256", length = 64)) Sha256Digest sha256) {

	public FileMetadata {
		originalName = DomainGuard.maxLength(originalName, 255, "O nome do ficheiro");
		contentType = DomainGuard.maxLength(contentType, 127, "O tipo do ficheiro");
		DomainGuard.notNull(sizeBytes, "O tamanho do ficheiro");
		DomainGuard.require(sizeBytes >= 0, "O tamanho do ficheiro não pode ser negativo.");
	}

	public static FileMetadata declared(String originalName, String contentType, long sizeBytes) {
		return new FileMetadata(originalName, contentType, sizeBytes, null);
	}

	public FileMetadata confirmed(long actualSizeBytes, Sha256Digest digest) {
		return new FileMetadata(originalName, contentType, actualSizeBytes, DomainGuard.notNull(digest, "O hash do ficheiro"));
	}

	public boolean hasDigest() {
		return sha256 != null;
	}

	public boolean isImage() {
		return contentType.startsWith("image/");
	}

}

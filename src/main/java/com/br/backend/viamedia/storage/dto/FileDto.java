package com.br.backend.viamedia.storage.dto;

import com.br.backend.viamedia.storage.enums.FileVisibility;
import com.br.backend.viamedia.storage.enums.StoredFileStatus;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Ficheiro registado, como devolvido aos clientes: o identificador a usar nos outros pedidos, o estado, os
 * metadados e, só nos ficheiros públicos, o link permanente. Os privados leem-se por link assinado. Enquanto está
 * pendente, o tamanho é o declarado e o SHA-256 ainda não existe.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public record FileDto(
		UUID id,
		String originalName,
		String contentType,
		Long sizeBytes,
		String sha256,
		FileVisibility visibility,
		StoredFileStatus status,
		String publicUrl,
		Instant createdAt) {

	public static FileDto of(StoredFileDto file) {
		String publicUrl = Optional.of(file).filter(stored -> stored.getVisibility().isPubliclyReadable()).map(StoredFileDto::getUrl).orElse(null);
		return new FileDto(file.getId(), file.getOriginalName(), file.getContentType(), file.getSizeBytes(), file.getSha256(), file.getVisibility(),
				file.getStatus(), publicUrl, file.getCreatedAt());
	}

}

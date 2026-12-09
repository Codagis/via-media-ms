package com.br.backend.viamedia.storage.dto;

import com.br.backend.viamedia.storage.enums.FileVisibility;
import com.br.backend.viamedia.storage.enums.StorageProvider;
import com.br.backend.viamedia.storage.enums.StoredFileStatus;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Ficheiro guardado, como lido da base de dados: onde está no armazenamento, quem o enviou, o estado e os
 * metadados (nome, tipo, tamanho e SHA-256).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Data
public class StoredFileDto {

	private UUID id;

	private StorageProvider provider;

	private String bucket;

	private String objectKey;

	private String url;

	private FileVisibility visibility;

	private String originalName;

	private String contentType;

	private Long sizeBytes;

	private String sha256;

	private UUID uploadedBy;

	private StoredFileStatus status;

	private Instant createdAt;

}

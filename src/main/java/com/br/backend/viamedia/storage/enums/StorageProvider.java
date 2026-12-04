package com.br.backend.viamedia.storage.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Fornecedor de armazenamento de objetos na nuvem onde ficam os ficheiros enviados para a plataforma.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum StorageProvider implements DomainEnum {

	CLOUDFLARE_R2("Cloudflare R2", "Armazenamento compatível com S3, sem custos de saída."),

	GOOGLE_CLOUD_STORAGE("Google Cloud Storage", "Armazenamento de objetos da Google Cloud.");

	private final String label;

	private final String description;

}

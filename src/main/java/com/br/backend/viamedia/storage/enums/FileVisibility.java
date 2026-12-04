package com.br.backend.viamedia.storage.enums;

import com.br.backend.viamedia.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Visibilidade de um ficheiro no armazenamento: público (servido por CDN) ou privado (acesso por link assinado).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum FileVisibility implements DomainEnum {

	PUBLIC("Público", "Logótipos e imagens públicas, servidos por CDN.", true),

	PRIVATE("Privado", "Documentos e comprovativos, acessíveis só por link assinado e temporário.", false);

	private final String label;

	private final String description;

	private final boolean publiclyReadable;

}

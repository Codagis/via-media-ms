package com.br.backend.viamedia.commons.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.UUID;

/**
 * Referência a um ficheiro guardado no armazenamento na nuvem (Cloudflare R2 ou Google Cloud Storage):
 * o identificador do registo em {@code stored_file}, que garante a integridade referencial, e o link
 * HTTPS do objeto, pronto a ser entregue aos clientes.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record FileReference(
		@Column(name = "file_id") UUID fileId,
		@Column(name = "file_url", length = 2048) String url) {

	public static final int MAXIMUM_URL_LENGTH = 2048;

	private static final String SECURE_SCHEME = "https://";

	public FileReference {
		DomainGuard.notNull(fileId, "O ficheiro");
		url = DomainGuard.maxLength(url, MAXIMUM_URL_LENGTH, "O link do ficheiro");
		DomainGuard.require(url.startsWith(SECURE_SCHEME), "O link do ficheiro tem de usar HTTPS.");
	}

	public static FileReference of(UUID fileId, String url) {
		return new FileReference(fileId, url);
	}

}

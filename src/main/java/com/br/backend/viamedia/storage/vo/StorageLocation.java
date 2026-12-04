package com.br.backend.viamedia.storage.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.FileReference;
import com.br.backend.viamedia.storage.enums.FileVisibility;
import com.br.backend.viamedia.storage.enums.StorageProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * Localização de um objeto no armazenamento na nuvem: fornecedor (Cloudflare R2 ou Google Cloud
 * Storage), bucket, chave do objeto, link HTTPS e visibilidade.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record StorageLocation(
		@Enumerated(EnumType.STRING) @Column(name = "provider", length = 25) StorageProvider provider,
		@Column(name = "bucket", length = 222) String bucket,
		@Column(name = "object_key", length = 1024) String objectKey,
		@Column(name = "url", length = FileReference.MAXIMUM_URL_LENGTH) String url,
		@Enumerated(EnumType.STRING) @Column(name = "visibility", length = 10) FileVisibility visibility) {

	public StorageLocation {
		DomainGuard.notNull(provider, "O fornecedor de armazenamento");
		bucket = DomainGuard.maxLength(bucket, 222, "O bucket");
		objectKey = DomainGuard.maxLength(objectKey, 1024, "A chave do objeto");
		url = DomainGuard.maxLength(url, FileReference.MAXIMUM_URL_LENGTH, "O link do ficheiro");
		DomainGuard.notNull(visibility, "A visibilidade");
	}

	public boolean isPublic() {
		return visibility.isPubliclyReadable();
	}

}

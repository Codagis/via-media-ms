package com.br.backend.viamedia.storage.config;

import com.br.backend.viamedia.storage.enums.StorageProvider;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.Optional;

/**
 * Configuração do armazenamento de ficheiros compatível com S3 (Cloudflare R2): endereço, credenciais, buckets
 * privado e público, validade dos links assinados e limites (tamanho, ficheiros por ZIP e envios por concluir de
 * cada pessoa numa janela de tempo). Sem endereço, credenciais ou bucket privado, a API
 * arranca na mesma, mas recusa os envios com {@code storage_unavailable}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Validated
@ConfigurationProperties("via-media.storage")
public record StorageProperties(
		@NotNull StorageProvider provider,
		String endpoint,
		@NotBlank String region,
		String accessKeyId,
		String secretAccessKey,
		String privateBucket,
		String publicBucket,
		String publicBaseUrl,
		@NotNull Duration uploadUrlLifespan,
		@NotNull Duration downloadUrlLifespan,
		@NotNull DataSize maximumFileSize,
		@Min(1) @Max(500) int maximumArchiveFiles,
		@Min(1) @Max(1000) int maximumPendingUploads,
		@NotNull Duration pendingUploadWindow) {

	private static final String SECURE_SCHEME = "https://";

	public boolean configured() {
		return hasText(endpoint) && hasText(accessKeyId) && hasText(secretAccessKey) && hasText(privateBucket);
	}

	public boolean publicBucketConfigured() {
		return hasText(publicBucket) && Optional.ofNullable(publicBaseUrl).filter(url -> url.startsWith(SECURE_SCHEME)).isPresent();
	}

	public String canonicalUrl(String bucket, String objectKey) {
		return stripTrailingSlash(endpoint) + "/" + bucket + "/" + objectKey;
	}

	public String publicUrl(String objectKey) {
		return stripTrailingSlash(publicBaseUrl) + "/" + objectKey;
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}

	private static String stripTrailingSlash(String url) {
		return url.replaceAll("/+$", "");
	}

}

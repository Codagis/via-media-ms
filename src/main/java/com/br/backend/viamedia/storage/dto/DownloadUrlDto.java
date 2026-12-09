package com.br.backend.viamedia.storage.dto;

import java.time.Instant;

/**
 * Link assinado e temporário para ler um ficheiro privado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public record DownloadUrlDto(String url, Instant expiresAt) {

}

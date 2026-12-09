package com.br.backend.viamedia.storage.s3;

import java.time.Instant;
import java.util.Map;

/**
 * Pedido HTTP assinado e temporário para o armazenamento: o endereço, os cabeçalhos que o cliente tem de enviar
 * tal como foram assinados e o instante em que deixa de valer.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public record PresignedRequest(String url, Map<String, String> headers, Instant expiresAt) {

	public PresignedRequest {
		headers = Map.copyOf(headers);
	}

}

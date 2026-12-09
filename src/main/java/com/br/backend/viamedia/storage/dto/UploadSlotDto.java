package com.br.backend.viamedia.storage.dto;

import com.br.backend.viamedia.storage.enums.FileVisibility;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Link assinado para o cliente enviar o ficheiro diretamente para o armazenamento: o id do ficheiro (já registado
 * como pendente), o método, o endereço, os cabeçalhos obrigatórios e a validade. Depois do envio, o cliente usa o
 * id nos outros pedidos; a API confirma o ficheiro na primeira utilização.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public record UploadSlotDto(
		UUID fileId,
		String objectKey,
		FileVisibility visibility,
		String method,
		String url,
		Map<String, String> headers,
		Instant expiresAt) {

	public UploadSlotDto {
		headers = Map.copyOf(headers);
	}

}

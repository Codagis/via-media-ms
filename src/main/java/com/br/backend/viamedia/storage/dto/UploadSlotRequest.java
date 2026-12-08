package com.br.backend.viamedia.storage.dto;

import com.br.backend.viamedia.storage.enums.FileVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Pedido de um link assinado para enviar um ficheiro: o nome, o tipo e o tamanho declarados e a visibilidade
 * (privado por omissão; público só para imagens como logótipos).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public record UploadSlotRequest(
		@NotBlank @Size(max = 255) String fileName,
		@NotBlank @Size(max = 127) String contentType,
		@NotNull @Positive Long sizeBytes,
		FileVisibility visibility) {

}

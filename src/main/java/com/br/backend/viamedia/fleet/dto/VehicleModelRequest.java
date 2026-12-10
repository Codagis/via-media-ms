package com.br.backend.viamedia.fleet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Pedido para incluir no catálogo uma marca ou um modelo que não está na lista: só a marca e o modelo (as versões não
 * mudam o carro) e uma nota opcional.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record VehicleModelRequest(
		@NotBlank(message = "Indique a marca.") @Size(max = 60, message = "A marca tem no máximo 60 caracteres.") String brand,
		@NotBlank(message = "Indique o modelo.") @Size(max = 80, message = "O modelo tem no máximo 80 caracteres.") String model,
		@Size(max = 500, message = "As observações têm no máximo 500 caracteres.") String note) {
}

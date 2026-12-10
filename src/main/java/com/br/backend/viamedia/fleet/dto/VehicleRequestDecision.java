package com.br.backend.viamedia.fleet.dto;

import com.br.backend.viamedia.fleet.enums.UberCategory;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Decisão da Via Media sobre um pedido de inclusão: incluir o modelo com as categorias da Uber que faz (pelo menos
 * uma) ou recusar com o motivo.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record VehicleRequestDecision(
		@NotNull(message = "Indique se o modelo entra na lista.") Boolean add,
		Set<UberCategory> categories,
		@Size(max = 500, message = "A nota tem no máximo 500 caracteres.") String note) {
}

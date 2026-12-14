package com.br.backend.viamedia.organization.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Pedido de um IBAN novo para a conta: o IBAN (com ou sem espaços) e o id do comprovativo bancário, já enviado com
 * {@code POST /api/v1/files/uploads}. O titular tem de ser a própria empresa, o que a Via Media confere no
 * comprovativo antes de o validar.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 14/12/2026
 */
public record IbanChangeRequest(
		@NotBlank(message = "Indique o IBAN.") @Size(max = 50, message = "IBAN inválido: confira as letras e os algarismos.") String iban,
		@NotNull(message = "Anexe o comprovativo bancário.") UUID proofFileId) {
}

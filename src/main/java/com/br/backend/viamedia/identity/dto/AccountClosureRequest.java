package com.br.backend.viamedia.identity.dto;

import jakarta.validation.constraints.AssertTrue;

/**
 * Pedido de encerramento da própria conta. A pessoa confirma que percebeu que o acesso e os dados pessoais deixam de
 * existir (os dados fiscais ficam 10 anos).
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record AccountClosureRequest(
		@AssertTrue(message = "Confirme que quer encerrar a conta: o acesso e os dados pessoais deixam de existir.") boolean confirmed) {
}

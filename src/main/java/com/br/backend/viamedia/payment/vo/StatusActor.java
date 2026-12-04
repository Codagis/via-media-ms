package com.br.backend.viamedia.payment.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;

import java.util.UUID;

/**
 * Autor de uma mudança de estado num pagamento, com o nome que fica visível no histórico mesmo que a
 * conta seja apagada.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public record StatusActor(UUID id, String name) {

	public static final StatusActor SYSTEM = new StatusActor(null, "Sistema");

	public StatusActor {
		name = DomainGuard.maxLength(name, 150, "O nome do autor");
	}

}

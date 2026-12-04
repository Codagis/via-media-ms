package com.br.backend.viamedia.commons.exception;

import java.io.Serial;

/**
 * O pedido entra em conflito com o estado atual (por exemplo, um e-mail que já está registado). A API
 * responde 409.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public class ResourceConflictException extends RuntimeException {

	@Serial
	private static final long serialVersionUID = 1L;

	public ResourceConflictException(String message) {
		super(message);
	}

}

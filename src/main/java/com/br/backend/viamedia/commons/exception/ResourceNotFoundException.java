package com.br.backend.viamedia.commons.exception;

import java.io.Serial;

/**
 * O recurso pedido não existe ou não está visível para quem o pede. A API responde 404 sem revelar se o
 * recurso existe noutra conta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public class ResourceNotFoundException extends RuntimeException {

	@Serial
	private static final long serialVersionUID = 1L;

	public ResourceNotFoundException(String message) {
		super(message);
	}

}

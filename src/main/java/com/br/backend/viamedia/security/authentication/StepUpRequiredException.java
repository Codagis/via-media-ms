package com.br.backend.viamedia.security.authentication;

import java.io.Serial;

/**
 * A operação é sensível e exige um login recente com o segundo fator (step-up, RFC 9470). O cliente deve pedir um novo login com o código TOTP e repetir o pedido.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public class StepUpRequiredException extends RuntimeException {

	@Serial
	private static final long serialVersionUID = 1L;

	public StepUpRequiredException(String message) {
		super(message);
	}

}

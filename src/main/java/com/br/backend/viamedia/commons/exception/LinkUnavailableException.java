package com.br.backend.viamedia.commons.exception;

import lombok.Getter;

import java.io.Serial;

/**
 * Um link de uso único (convite ou ativação) já não pode ser usado: expirou, já foi usado ou foi cancelado. A API
 * responde 409 com um código estável ({@code invitation_expired}, {@code invitation_used} ou
 * {@code invitation_cancelled}), para o ecrã mostrar o aviso certo.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Getter
public class LinkUnavailableException extends ResourceConflictException {

	@Serial
	private static final long serialVersionUID = 1L;

	private final String code;

	public LinkUnavailableException(String code, String message) {
		super(message);
		this.code = code;
	}

}

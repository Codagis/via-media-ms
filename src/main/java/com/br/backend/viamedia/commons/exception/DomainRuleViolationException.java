package com.br.backend.viamedia.commons.exception;

import java.io.Serial;

/**
 * Exceção lançada quando uma regra de negócio do domínio é violada, por exemplo um valor inválido
 * num value object ou uma transição de estado não permitida numa entidade.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public class DomainRuleViolationException extends RuntimeException {

	@Serial
	private static final long serialVersionUID = 1L;

	public DomainRuleViolationException(String message) {
		super(message);
	}

}

package com.br.backend.viamedia.security.authentication;

import org.springframework.security.authentication.DisabledException;

import java.io.Serial;
import java.util.Optional;

/**
 * A conta está suspensa: não entra em nada (401 {@code account_suspended}). Leva o motivo da suspensão, para a pessoa
 * o ver na mensagem do erro, já que suspensa não consegue ler o próprio perfil.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public class AccountSuspendedException extends DisabledException {

	@Serial
	private static final long serialVersionUID = 1L;

	private static final String WITHOUT_REASON = "A conta está suspensa. Contacte a Via Media.";

	private final String reason;

	public AccountSuspendedException(String reason) {
		super(WITHOUT_REASON);
		this.reason = reason;
	}

	public String detail() {
		return Optional.ofNullable(reason)
				.filter(text -> !text.isBlank())
				.map(text -> "A conta está suspensa. Motivo: " + text.strip() + " Contacte a Via Media.")
				.orElse(WITHOUT_REASON);
	}

}

package com.br.backend.viamedia.security.authorization;

import lombok.Getter;
import org.springframework.security.authorization.AuthorizationDecision;

import java.io.Serial;

/**
 * Recusa de acesso com motivo: permite responder ao cliente com um código preciso (por exemplo,
 * segundo fator em falta) em vez de um 403 genérico.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Getter
public final class AccessRestriction extends AuthorizationDecision {

	public static final AccessRestriction MFA_REQUIRED = new AccessRestriction("mfa_required",
			"Esta conta exige o segundo fator de autenticação. Entre novamente e confirme o código.");

	public static final AccessRestriction ACCOUNT_BLOCKED = new AccessRestriction("account_blocked",
			"A conta está bloqueada: só é possível consultar dados e recorrer da decisão.");

	@Serial
	private static final long serialVersionUID = 1L;

	private final String code;

	private final String detail;

	private AccessRestriction(String code, String detail) {
		super(false);
		this.code = code;
		this.detail = detail;
	}

}

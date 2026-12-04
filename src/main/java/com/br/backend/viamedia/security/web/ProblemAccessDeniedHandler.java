package com.br.backend.viamedia.security.web;

import com.br.backend.viamedia.security.authorization.AccessRestriction;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Optional;

/**
 * Resposta 403 no formato RFC 9457. Quando falta o segundo fator, responde com o código
 * {@code mfa_required} e o erro {@code insufficient_user_authentication} da RFC 9470, para o cliente
 * pedir um novo login com o código TOTP.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Component
@RequiredArgsConstructor
public class ProblemAccessDeniedHandler implements AccessDeniedHandler {

	private static final String INSUFFICIENT_AUTHENTICATION = "Bearer error=\"insufficient_user_authentication\", "
			+ "error_description=\"O segundo fator de autenticação é obrigatório\"";

	private final ProblemResponseWriter writer;

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception) throws IOException {
		Optional<AccessRestriction> restriction = restrictionOf(exception);
		restriction.filter(AccessRestriction.MFA_REQUIRED::equals)
				.ifPresent(required -> response.setHeader(HttpHeaders.WWW_AUTHENTICATE, INSUFFICIENT_AUTHENTICATION));
		writer.write(request, response, HttpStatus.FORBIDDEN,
				restriction.map(AccessRestriction::getCode).orElse("forbidden"),
				"Acesso recusado",
				restriction.map(AccessRestriction::getDetail).orElse("Não tem permissão para esta operação."));
	}

	public static Optional<AccessRestriction> restrictionOf(AccessDeniedException exception) {
		return Optional.of(exception)
				.filter(AuthorizationDeniedException.class::isInstance)
				.map(AuthorizationDeniedException.class::cast)
				.map(AuthorizationDeniedException::getAuthorizationResult)
				.filter(AccessRestriction.class::isInstance)
				.map(AccessRestriction.class::cast);
	}

}

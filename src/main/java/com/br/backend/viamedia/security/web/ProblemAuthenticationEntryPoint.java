package com.br.backend.viamedia.security.web;

import com.br.backend.viamedia.security.authentication.AccountNotProvisionedException;
import com.br.backend.viamedia.security.authentication.AccountSuspendedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

/**
 * Resposta 401: mantém o cabeçalho {@code WWW-Authenticate} do padrão Bearer (RFC 6750) e devolve um
 * corpo RFC 9457 com um código que distingue token inválido, conta sem registo e conta suspensa. Na conta suspensa,
 * o {@code detail} leva o motivo da suspensão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Component
@RequiredArgsConstructor
public class ProblemAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private static final Problem INVALID_TOKEN = new Problem("invalid_token", "Autenticação necessária",
			"Envie um token de acesso válido no cabeçalho Authorization.");

	private static final Map<Class<?>, Problem> PROBLEMS = Map.of(
			AccountNotProvisionedException.class, new Problem("account_not_provisioned", "Conta inexistente",
					"A identidade não está associada a nenhuma conta da Via Media."),
			AccountSuspendedException.class, new Problem("account_suspended", "Conta suspensa", "A conta está suspensa. Contacte a Via Media."));

	private final BearerTokenAuthenticationEntryPoint bearer = new BearerTokenAuthenticationEntryPoint();

	private final ProblemResponseWriter writer;

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception) throws IOException {
		bearer.commence(request, response, exception);
		Problem problem = Optional.ofNullable(PROBLEMS.get(exception.getClass())).orElse(INVALID_TOKEN);
		String detail = Optional.of(exception)
				.filter(AccountSuspendedException.class::isInstance)
				.map(AccountSuspendedException.class::cast)
				.map(AccountSuspendedException::detail)
				.orElse(problem.detail());
		writer.write(request, response, HttpStatus.UNAUTHORIZED, problem.code(), problem.title(), detail);
	}

	private record Problem(String code, String title, String detail) {

	}

}

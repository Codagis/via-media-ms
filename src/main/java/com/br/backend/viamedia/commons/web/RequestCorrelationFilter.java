package com.br.backend.viamedia.commons.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Identifica cada pedido HTTP com um id de correlação: reaproveita o cabeçalho {@code X-Request-Id} quando
 * vem válido ou gera um novo, devolve-o na resposta e deixa-o no MDC para os registos de log e para a
 * auditoria automática das alterações na base de dados.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestCorrelationFilter extends OncePerRequestFilter {

	public static final String REQUEST_ID = "requestId";

	public static final String HEADER = "X-Request-Id";

	private static final Pattern ACCEPTED_ID = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
		String requestId = Optional.ofNullable(request.getHeader(HEADER))
				.filter(ACCEPTED_ID.asMatchPredicate())
				.orElseGet(() -> UUID.randomUUID().toString());
		MDC.put(REQUEST_ID, requestId);
		response.setHeader(HEADER, requestId);
		try {
			chain.doFilter(request, response);
		}
		finally {
			MDC.remove(REQUEST_ID);
		}
	}

}

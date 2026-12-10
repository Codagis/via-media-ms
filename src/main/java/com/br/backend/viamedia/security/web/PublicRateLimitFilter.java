package com.br.backend.viamedia.security.web;

import com.br.backend.viamedia.security.config.RateLimitProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.ToIntFunction;

/**
 * Limite de pedidos por endereço IP nas rotas públicas que escrevem: o cadastro de empresa, o do motorista
 * independente e o funil do cadastro.
 * Cada IP tem um número de pedidos por janela de tempo; acima disso responde {@code 429 too_many_requests}, com
 * {@code Retry-After}. As contagens ficam em memória, por instância da API, e as janelas vencidas são limpas
 * quando há muitos endereços contados.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@RequiredArgsConstructor
public class PublicRateLimitFilter extends OncePerRequestFilter {

	private static final int MAXIMUM_TRACKED_ADDRESSES = 10_000;

	private static final Map<String, ToIntFunction<RateLimitProperties>> LIMITS = Map.of(
			"/api/v1/signup", RateLimitProperties::signups,
			"/api/v1/signup/independent", RateLimitProperties::signups,
			"/api/v1/signup/track", RateLimitProperties::funnelEvents);

	private final RateLimitProperties properties;

	private final ProblemResponseWriter writer;

	private final ConcurrentMap<String, Window> windows = new ConcurrentHashMap<>();

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !HttpMethod.POST.matches(request.getMethod()) || !LIMITS.containsKey(request.getRequestURI());
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
		String route = request.getRequestURI();
		Instant now = Instant.now();
		Window window = count(route + "|" + request.getRemoteAddr(), now);
		if (window.requests().get() <= LIMITS.get(route).applyAsInt(properties)) {
			chain.doFilter(request, response);
			return;
		}
		response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(Math.max(1, Duration.between(now, window.end()).toSeconds())));
		writer.write(request, response, HttpStatus.TOO_MANY_REQUESTS, "too_many_requests", "Demasiados pedidos",
				"Fez demasiados pedidos seguidos. Tente de novo mais tarde.");
	}

	private Window count(String key, Instant now) {
		forgetExpired(now);
		Window window = windows.compute(key, (address, current) -> Optional.ofNullable(current)
				.filter(open -> open.end().isAfter(now))
				.orElseGet(() -> new Window(now.plus(properties.window()), new AtomicInteger())));
		window.requests().incrementAndGet();
		return window;
	}

	private void forgetExpired(Instant now) {
		if (windows.size() > MAXIMUM_TRACKED_ADDRESSES) {
			windows.values().removeIf(window -> !window.end().isAfter(now));
		}
	}

	private record Window(Instant end, AtomicInteger requests) {
	}

}

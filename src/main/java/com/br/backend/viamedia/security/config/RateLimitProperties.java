package com.br.backend.viamedia.security.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Limite de pedidos por endereço IP nas rotas públicas (sem sessão): quantos cadastros e quantos passos do funil
 * cada IP pode fazer em cada janela de tempo. Atrás de um proxy, o IP só é o do cliente com
 * {@code server.forward-headers-strategy} ligado.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Validated
@ConfigurationProperties("via-media.rate-limit")
public record RateLimitProperties(
		@NotNull Duration window,
		@Min(1) int signups,
		@Min(1) int funnelEvents) {
}

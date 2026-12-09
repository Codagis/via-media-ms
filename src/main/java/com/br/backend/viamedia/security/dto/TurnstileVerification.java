package com.br.backend.viamedia.security.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Resposta da Cloudflare à verificação de um token Turnstile: só interessa se o desafio foi resolvido.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TurnstileVerification(boolean success) {
}

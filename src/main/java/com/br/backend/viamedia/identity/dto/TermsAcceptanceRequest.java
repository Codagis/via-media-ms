package com.br.backend.viamedia.identity.dto;

import jakarta.validation.constraints.AssertTrue;

/**
 * Aceite da versão em vigor dos termos de uso e da política de privacidade, pedido quando sai uma nova versão.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public record TermsAcceptanceRequest(
		@AssertTrue(message = "Aceite os termos de uso e a política de privacidade para continuar.") boolean acceptedTerms) {
}

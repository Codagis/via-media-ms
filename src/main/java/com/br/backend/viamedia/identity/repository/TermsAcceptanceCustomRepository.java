package com.br.backend.viamedia.identity.repository;

import java.util.UUID;

/**
 * Consultas de leitura dos aceites dos termos de uso e da política de privacidade.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface TermsAcceptanceCustomRepository {

	boolean hasAccepted(UUID userId, String termsVersion, String privacyVersion);

}

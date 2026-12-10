package com.br.backend.viamedia.identity.dto;

import lombok.Data;

import java.time.Instant;

/**
 * Um aceite dos termos de uso e da política de privacidade na exportação RGPD.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Data
public class ExportedConsentDto {

	private String termsVersion;

	private String privacyVersion;

	private Instant acceptedAt;

}

package com.br.backend.viamedia.campaign.vo;

import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Prova da aceitação eletrónica dos termos de uma campanha: a versão exata do contrato e o seu hash,
 * quem aceitou, quando e a partir de que endereço IP e navegador.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Embeddable
public record TermsAcceptance(
		@Column(name = "accepted_contract_id") UUID contractId,
		@Embedded
		@AttributeOverride(name = "value", column = @Column(name = "accepted_sha256", length = 64))
		Sha256Digest contractHash,
		@Column(name = "accepted_ip", length = 45) String ipAddress,
		@Column(name = "accepted_user_agent", length = 500) String userAgent,
		@Column(name = "accepted_at") Instant acceptedAt,
		@Column(name = "accepted_by") UUID acceptedBy) {

	public TermsAcceptance {
		DomainGuard.notNull(contractId, "O contrato");
		DomainGuard.notNull(contractHash, "O hash do contrato");
		ipAddress = DomainGuard.maxLength(ipAddress, 45, "O endereço IP");
		userAgent = DomainGuard.optionalMaxLength(userAgent, 500, "O navegador");
		DomainGuard.notNull(acceptedAt, "O instante da aceitação");
		DomainGuard.notNull(acceptedBy, "Quem aceitou");
	}

	public static TermsAcceptance now(UUID contractId, Sha256Digest contractHash, String ipAddress, String userAgent, UUID acceptedBy) {
		return new TermsAcceptance(contractId, contractHash, ipAddress, userAgent, Instant.now().truncatedTo(ChronoUnit.MICROS), acceptedBy);
	}

}

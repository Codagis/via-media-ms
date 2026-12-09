package com.br.backend.viamedia.identity.entity;

import com.br.backend.viamedia.commons.entity.CreatedEntity;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Aceite dos termos de uso e da política de privacidade por uma pessoa: as versões aceites e a data e hora
 * ({@code created_at}). Nunca é alterado; um novo aceite é um novo registo.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "terms_acceptance", indexes = @Index(name = "ix_terms_acceptance_user", columnList = "user_id, created_at"))
public class TermsAcceptance extends CreatedEntity {

	private static final int MAXIMUM_VERSION_LENGTH = 20;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(name = "terms_version", nullable = false, updatable = false, length = MAXIMUM_VERSION_LENGTH)
	private String termsVersion;

	@Column(name = "privacy_version", nullable = false, updatable = false, length = MAXIMUM_VERSION_LENGTH)
	private String privacyVersion;

	public TermsAcceptance(UUID userId, String termsVersion, String privacyVersion) {
		this.userId = DomainGuard.notNull(userId, "A pessoa");
		this.termsVersion = DomainGuard.maxLength(termsVersion, MAXIMUM_VERSION_LENGTH, "A versão dos termos");
		this.privacyVersion = DomainGuard.maxLength(privacyVersion, MAXIMUM_VERSION_LENGTH, "A versão da política de privacidade");
	}

}

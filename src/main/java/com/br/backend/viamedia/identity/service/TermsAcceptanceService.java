package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.identity.config.LegalProperties;
import com.br.backend.viamedia.identity.entity.TermsAcceptance;
import com.br.backend.viamedia.identity.repository.TermsAcceptanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Novo aceite dos termos de uso e da política de privacidade quando a Via Media publica uma nova versão
 * ({@code via-media.legal}). Grava as versões aceites com a data e a hora; repetir o aceite da mesma versão não grava
 * outro registo.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class TermsAcceptanceService {

	private final TermsAcceptanceRepository acceptances;

	private final LegalProperties legal;

	@Transactional
	public void acceptCurrent(UUID userId) {
		if (acceptances.hasAccepted(userId, legal.termsVersion(), legal.privacyVersion())) {
			return;
		}
		acceptances.save(new TermsAcceptance(userId, legal.termsVersion(), legal.privacyVersion()));
	}

}

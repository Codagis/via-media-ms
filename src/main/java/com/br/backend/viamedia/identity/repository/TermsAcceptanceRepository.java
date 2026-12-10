package com.br.backend.viamedia.identity.repository;

import com.br.backend.viamedia.identity.entity.TermsAcceptance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos aceites dos termos de uso e da política de privacidade.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
public interface TermsAcceptanceRepository extends JpaRepository<TermsAcceptance, UUID>, TermsAcceptanceCustomRepository {
}

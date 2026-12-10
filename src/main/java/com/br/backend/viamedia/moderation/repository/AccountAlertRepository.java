package com.br.backend.viamedia.moderation.repository;

import com.br.backend.viamedia.moderation.entity.AccountAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos alertas e bloqueios enviados às pessoas.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
public interface AccountAlertRepository extends JpaRepository<AccountAlert, UUID>, AccountAlertCustomRepository {
}

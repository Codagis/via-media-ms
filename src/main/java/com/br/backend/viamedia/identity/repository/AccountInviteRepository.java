package com.br.backend.viamedia.identity.repository;

import com.br.backend.viamedia.identity.entity.AccountInvite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositório dos convites de ativação de conta. A escrita usa a entidade {@link AccountInvite}; as consultas de
 * leitura estão em {@link AccountInviteCustomRepository}, implementadas com SQL nativo em
 * {@link AccountInviteRepositoryImpl}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public interface AccountInviteRepository extends JpaRepository<AccountInvite, UUID>, AccountInviteCustomRepository {
}

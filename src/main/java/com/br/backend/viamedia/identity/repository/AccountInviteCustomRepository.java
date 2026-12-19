package com.br.backend.viamedia.identity.repository;

import com.br.backend.viamedia.identity.dto.InstallerInviteDto;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura dos convites de ativação de conta.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
public interface AccountInviteCustomRepository {

	Optional<UUID> findIdByTokenHash(String tokenHash);

	List<InstallerInviteDto> findPendingInstallerInvites(UUID agencyOrgId);

	Optional<InstallerInviteDto> findPendingInstallerInvite(UUID agencyOrgId, UUID inviteId);

	boolean existsPendingInstallerInvite(UUID agencyOrgId, String taxNumber);

}

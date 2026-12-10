package com.br.backend.viamedia.identity.repository;

import com.br.backend.viamedia.identity.dto.AuthenticatedUserDto;
import com.br.backend.viamedia.identity.dto.UserProfileDto;
import com.br.backend.viamedia.identity.dto.UserSearchFilter;
import com.br.backend.viamedia.identity.dto.UserSummaryDto;
import com.br.backend.viamedia.identity.enums.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de leitura das pessoas, devolvidas diretamente como DTOs.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
public interface UserCustomRepository {

	Optional<AuthenticatedUserDto> findAuthenticatedBySubject(String externalSubject);

	Optional<UserProfileDto> findProfile(UUID userId, String termsVersion, String privacyVersion);

	Page<UserSummaryDto> search(UserSearchFilter filter, Pageable pageable);

	boolean existsByEmail(String email);

	boolean existsWithRole(UserRole role);

}

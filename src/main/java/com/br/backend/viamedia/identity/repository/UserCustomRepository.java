package com.br.backend.viamedia.identity.repository;

import com.br.backend.viamedia.identity.dto.AuthenticatedUserDto;
import com.br.backend.viamedia.identity.dto.CompanyMemberDto;
import com.br.backend.viamedia.identity.dto.ExportedCampaignDto;
import com.br.backend.viamedia.identity.dto.ExportedConsentDto;
import com.br.backend.viamedia.identity.dto.ExportedPaymentDto;
import com.br.backend.viamedia.identity.dto.ExportedProfileDto;
import com.br.backend.viamedia.identity.dto.ExportedVehicleDto;
import com.br.backend.viamedia.identity.dto.UserProfileDto;
import com.br.backend.viamedia.identity.dto.UserSearchFilter;
import com.br.backend.viamedia.identity.dto.UserSummaryDto;
import com.br.backend.viamedia.identity.enums.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Consultas de leitura das pessoas, devolvidas diretamente como DTOs: o login, o perfil, a pesquisa, a exportação
 * dos dados pessoais (RGPD), o que impede o encerramento da conta e as pessoas de uma empresa.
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

	Optional<ExportedProfileDto> findExportedProfile(UUID userId);

	List<ExportedVehicleDto> findExportedVehicles(UUID userId);

	List<ExportedCampaignDto> findExportedCampaigns(UUID userId);

	List<ExportedPaymentDto> findExportedPayments(UUID userId);

	List<ExportedConsentDto> findExportedConsents(UUID userId);

	long countOpenMembers(UUID organizationId);

	List<CompanyMemberDto> findCompanyMembers(UUID organizationId, Set<UserRole> roles);

	long countActiveWithRole(UUID organizationId, UserRole role);

	boolean hasCampaignsInProgress(UUID userId, UUID organizationId, boolean wholeOrganization);

	boolean hasPendingPayments(UUID organizationId);

}

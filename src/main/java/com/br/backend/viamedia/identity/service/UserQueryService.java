package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.dto.PageResponse;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.identity.config.LegalProperties;
import com.br.backend.viamedia.identity.dto.UserProfileDto;
import com.br.backend.viamedia.identity.dto.UserSearchFilter;
import com.br.backend.viamedia.identity.dto.UserSummaryDto;
import com.br.backend.viamedia.identity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Consultas de leitura sobre pessoas: o perfil da pessoa autenticada e a listagem da administração.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserQueryService {

	private final UserRepository users;

	private final LegalProperties legal;

	public UserProfileDto profile(UUID userId) {
		return users.findProfile(userId, legal.termsVersion(), legal.privacyVersion()).orElseThrow(() -> new ResourceNotFoundException("Pessoa não encontrada."));
	}

	public PageResponse<UserSummaryDto> search(UserSearchFilter filter, Pageable page) {
		return PageResponse.of(users.search(filter, page));
	}

}

package com.br.backend.viamedia.identity.controller;

import com.br.backend.viamedia.identity.dto.UserProfileDto;
import com.br.backend.viamedia.identity.service.UserQueryService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Perfil da pessoa autenticada. Disponível mesmo antes de concluído o segundo fator, para que a
 * aplicação saiba que passos pedir a seguir.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 04/12/2026
 */
@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
public class MeController {

	private final UserQueryService queries;

	@GetMapping
	public UserProfileDto profile(@AuthenticationPrincipal AuthenticatedUser principal) {
		return queries.profile(principal.id());
	}

}

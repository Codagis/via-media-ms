package com.br.backend.viamedia.identity.controller;

import com.br.backend.viamedia.identity.dto.IndependentSignupDto;
import com.br.backend.viamedia.identity.dto.IndependentSignupRequest;
import com.br.backend.viamedia.identity.dto.SignupDto;
import com.br.backend.viamedia.identity.dto.SignupRequest;
import com.br.backend.viamedia.identity.dto.SignupTrackDto;
import com.br.backend.viamedia.identity.dto.SignupTrackRequest;
import com.br.backend.viamedia.identity.service.IndependentSignupService;
import com.br.backend.viamedia.identity.service.SignupService;
import com.br.backend.viamedia.identity.service.SignupTrackService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Cadastro público de empresas (T-00.02) e o funil do cadastro. Não exige sessão: quem se regista ainda não tem
 * conta, por isso têm limite de pedidos por IP e, no cadastro, o anti-bot quando está ligado. A conta criada fica
 * por validar e o responsável recebe por e-mail o link para confirmar o e-mail e definir a senha; depois de entrar,
 * lê a conta em {@code /api/v1/organizations/current}.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@RestController
@RequestMapping("/api/v1/signup")
@RequiredArgsConstructor
public class SignupController {

	private static final String CREATED_ACCOUNT_PATH = "/api/v1/organizations/current";

	private final SignupService signups;

	private final IndependentSignupService independentSignups;

	private final SignupTrackService tracks;

	@PostMapping
	public ResponseEntity<SignupDto> signUp(@Valid @RequestBody SignupRequest request, HttpServletRequest http, UriComponentsBuilder uris) {
		SignupDto created = signups.signUp(request, http.getRemoteAddr());
		return ResponseEntity.created(uris.path(CREATED_ACCOUNT_PATH).build().toUri()).body(created);
	}

	@PostMapping("/independent")
	public ResponseEntity<IndependentSignupDto> signUpIndependent(@Valid @RequestBody IndependentSignupRequest request, HttpServletRequest http,
			UriComponentsBuilder uris) {
		IndependentSignupDto created = independentSignups.signUp(request, http.getRemoteAddr());
		return ResponseEntity.created(uris.path(CREATED_ACCOUNT_PATH).build().toUri()).body(created);
	}

	@PostMapping("/track")
	public SignupTrackDto track(@Valid @RequestBody SignupTrackRequest request) {
		return tracks.record(request);
	}

}

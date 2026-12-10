package com.br.backend.viamedia.identity.controller;

import com.br.backend.viamedia.identity.dto.AccountClosureRequest;
import com.br.backend.viamedia.identity.dto.ContactChangeRequest;
import com.br.backend.viamedia.identity.dto.NotificationPreferenceDto;
import com.br.backend.viamedia.identity.dto.NotificationPreferencesRequest;
import com.br.backend.viamedia.identity.dto.PersonalDataExportDto;
import com.br.backend.viamedia.identity.dto.UserProfileDto;
import com.br.backend.viamedia.identity.service.AccountClosureService;
import com.br.backend.viamedia.identity.service.PersonalDataExportService;
import com.br.backend.viamedia.identity.service.ProfileService;
import com.br.backend.viamedia.security.authentication.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * O meu perfil (T-01.01): editar o contacto, as preferências de notificação, exportar os meus dados e encerrar a
 * conta. Tudo sobre a própria pessoa (a da sessão): não há como ler ou mudar os dados de outra.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
public class MyProfileController {

	private final ProfileService profiles;

	private final PersonalDataExportService exports;

	private final AccountClosureService closures;

	@PutMapping("/contact")
	public UserProfileDto changeContact(@AuthenticationPrincipal AuthenticatedUser principal, @Valid @RequestBody ContactChangeRequest request) {
		return profiles.changeContact(principal, request);
	}

	@GetMapping("/notification-preferences")
	public List<NotificationPreferenceDto> notificationPreferences(@AuthenticationPrincipal AuthenticatedUser principal) {
		return profiles.notificationPreferences(principal.id());
	}

	@PutMapping("/notification-preferences")
	public List<NotificationPreferenceDto> changeNotificationPreferences(@AuthenticationPrincipal AuthenticatedUser principal,
			@Valid @RequestBody NotificationPreferencesRequest request) {
		return profiles.changeNotificationPreferences(principal.id(), request);
	}

	@GetMapping("/data-export")
	public ResponseEntity<PersonalDataExportDto> exportData(@AuthenticationPrincipal AuthenticatedUser principal) {
		ContentDisposition attachment = ContentDisposition.attachment().filename("via-media-os-meus-dados-" + LocalDate.now() + ".json").build();
		return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, attachment.toString()).body(exports.export(principal.id()));
	}

	@PostMapping("/account-closure")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void closeAccount(@AuthenticationPrincipal AuthenticatedUser principal, @Valid @RequestBody AccountClosureRequest request) {
		closures.close(principal);
	}

}

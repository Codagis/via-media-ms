package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.validation.DomainGuard;
import com.br.backend.viamedia.identity.dto.SignupTrackDto;
import com.br.backend.viamedia.identity.dto.SignupTrackRequest;
import com.br.backend.viamedia.identity.entity.SignupTrack;
import com.br.backend.viamedia.identity.enums.SignupStep;
import com.br.backend.viamedia.identity.repository.SignupTrackRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Funil anónimo do cadastro público: começa um registo quando a pessoa abre o formulário e regista quando para
 * num erro (e em que parte). A conclusão é registada pelo próprio cadastro ({@link SignupService}), para só contar
 * quando a conta foi mesmo criada. Não guarda dados pessoais.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 08/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional
public class SignupTrackService {

	private static final String UNNAMED_ERROR_GROUP = "Formulário";

	private final SignupTrackRepository tracks;

	public SignupTrackDto record(SignupTrackRequest request) {
		SignupStep step = Optional.ofNullable(request.step()).orElse(SignupStep.STARTED);
		DomainGuard.require(step != SignupStep.DONE, "A conclusão do registo é feita pelo próprio cadastro.");
		SignupTrack track = Optional.ofNullable(request.id()).map(this::existing).orElseGet(() -> tracks.save(new SignupTrack(request.type())));
		if (step == SignupStep.ERROR) {
			track.fail(Optional.ofNullable(request.errorGroup()).filter(group -> !group.isBlank()).orElse(UNNAMED_ERROR_GROUP));
		}
		return new SignupTrackDto(track.getId());
	}

	private SignupTrack existing(UUID trackId) {
		return tracks.findById(trackId).orElseThrow(() -> new ResourceNotFoundException("Registo do cadastro não encontrado."));
	}

}

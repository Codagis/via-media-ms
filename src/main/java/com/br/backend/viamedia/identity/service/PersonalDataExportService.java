package com.br.backend.viamedia.identity.service;

import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.identity.dto.PersonalDataExportDto;
import com.br.backend.viamedia.identity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * «Exportar os meus dados» (US-22.02, direito de acesso do RGPD): junta o perfil, os veículos, as campanhas, os
 * pagamentos e os consentimentos da própria pessoa num só ficheiro. Só lê os dados de quem pede.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 10/12/2026
 */
@Service
@RequiredArgsConstructor
public class PersonalDataExportService {

	private final UserRepository users;

	@Transactional(readOnly = true)
	public PersonalDataExportDto export(UUID userId) {
		return new PersonalDataExportDto(
				Instant.now().truncatedTo(ChronoUnit.SECONDS),
				users.findExportedProfile(userId).orElseThrow(() -> new ResourceNotFoundException("Pessoa não encontrada.")),
				users.findExportedVehicles(userId),
				users.findExportedCampaigns(userId),
				users.findExportedPayments(userId),
				users.findExportedConsents(userId));
	}

}

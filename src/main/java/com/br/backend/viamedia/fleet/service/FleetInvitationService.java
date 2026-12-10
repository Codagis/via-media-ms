package com.br.backend.viamedia.fleet.service;

import com.br.backend.viamedia.commons.exception.LinkUnavailableException;
import com.br.backend.viamedia.commons.exception.ResourceNotFoundException;
import com.br.backend.viamedia.commons.vo.EmailAddress;
import com.br.backend.viamedia.commons.vo.Sha256Digest;
import com.br.backend.viamedia.fleet.dto.OpenFleetInvitation;
import com.br.backend.viamedia.fleet.entity.FleetInvitation;
import com.br.backend.viamedia.fleet.enums.FleetInvitationStatus;
import com.br.backend.viamedia.fleet.repository.FleetInvitationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Links de convite das frotas (US-03.02): abre um link pelo token, conferindo que existe, que não expirou e que
 * ainda não foi usado, e regista o uso quando o motorista se regista. Cada link é de um só uso.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@Service
@RequiredArgsConstructor
public class FleetInvitationService {

	private static final String NOT_FOUND = "Este link de convite não existe. Confira o endereço ou peça um novo à frota.";

	private final FleetInvitationRepository invitations;

	@Transactional(readOnly = true)
	public OpenFleetInvitation open(String token) {
		FleetInvitation invitation = usable(token);
		return new OpenFleetInvitation(invitation.getId(), invitation.getFleetOrgId(),
				Optional.ofNullable(invitation.getContactEmail()).map(EmailAddress::value).orElse(null));
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void accept(UUID invitationId, UUID driverId) {
		FleetInvitation invitation = invitations.findById(invitationId).orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		ensureUsable(invitation);
		invitation.accept(driverId);
		invitations.saveAndFlush(invitation);
	}

	private FleetInvitation usable(String token) {
		FleetInvitation invitation = Optional.ofNullable(token).filter(value -> !value.isBlank())
				.flatMap(value -> invitations.findIdByTokenHash(Sha256Digest.digestOf(value).value()))
				.flatMap(invitations::findById)
				.orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
		ensureUsable(invitation);
		return invitation;
	}

	private static void ensureUsable(FleetInvitation invitation) {
		if (invitation.getStatus() == FleetInvitationStatus.ACCEPTED) {
			throw new LinkUnavailableException("invitation_used", "Este link já foi usado. Se já tem conta, entre com ela; senão, peça um novo à frota.");
		}
		if (invitation.getStatus() == FleetInvitationStatus.EXPIRED || !Instant.now().isBefore(invitation.getExpiresAt())) {
			throw new LinkUnavailableException("invitation_expired", "Este link expirou. Peça um novo à frota.");
		}
	}

}

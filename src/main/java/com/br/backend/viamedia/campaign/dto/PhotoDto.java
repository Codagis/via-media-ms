package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.installation.enums.PhotoAngle;
import com.br.backend.viamedia.installation.enums.PhotoKind;

import java.time.Instant;
import java.util.UUID;

/**
 * Foto de um carro da campanha com um link temporário, sem a localização nem quem a tirou.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record PhotoDto(
		UUID id,
		UUID campaignVehicleId,
		PhotoKind kind,
		PhotoAngle angle,
		String url,
		Instant urlExpiresAt,
		String sha256,
		Instant capturedAt,
		Instant receivedAt,
		boolean flagged) {
}

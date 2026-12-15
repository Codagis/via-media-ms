package com.br.backend.viamedia.campaign.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Dano registado pelo instalador, com um link temporário para a foto.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record DamageDto(
		UUID id,
		String plate,
		String note,
		String photoUrl,
		Instant at,
		String recordedBy) {
}

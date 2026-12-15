package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.installation.enums.PhotoAngle;
import com.br.backend.viamedia.installation.enums.PhotoKind;

import java.time.Instant;
import java.util.UUID;
import lombok.Data;

/**
 * Foto de instalação ou de remoção de um carro da campanha, sem a localização nem quem a tirou.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class PhotoRowDto {

	private UUID id;

	private UUID campaignVehicleId;

	private PhotoKind kind;

	private PhotoAngle angle;

	private UUID fileId;

	private String sha256;

	private Instant capturedAt;

	private Instant receivedAt;

	private boolean flagged;

}

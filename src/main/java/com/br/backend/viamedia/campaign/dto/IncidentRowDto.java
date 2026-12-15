package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.IncidentStatus;
import com.br.backend.viamedia.campaign.enums.IncidentType;

import java.time.Instant;
import java.util.UUID;
import lombok.Data;

/**
 * Incidente comunicado num carro da campanha, sem a descrição escrita pelo participante.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
@Data
public class IncidentRowDto {

	private UUID id;

	private UUID campaignVehicleId;

	private String plate;

	private IncidentType type;

	private IncidentStatus status;

	private Instant openedAt;

	private Instant resolvedAt;

}

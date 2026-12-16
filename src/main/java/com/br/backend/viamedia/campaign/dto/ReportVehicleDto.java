package com.br.backend.viamedia.campaign.dto;

import com.br.backend.viamedia.campaign.enums.CampaignVehicleStatus;
import com.br.backend.viamedia.commons.enums.VehicleCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Carro instalado no relatório final, com os quilómetros e as fotos da instalação, sem a frota nem o motorista.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 15/12/2026
 */
public record ReportVehicleDto(
		UUID campaignVehicleId,
		String plate,
		VehicleCategory category,
		String zone,
		CampaignVehicleStatus status,
		Instant installedAt,
		Instant removedAt,
		BigDecimal km,
		List<ReportPhotoDto> photos) {
}
